package com.apexcode.judge.sandbox.service;

import cn.hutool.core.date.StopWatch;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.sandbox.callback.DockerStartResultCallback;
import com.apexcode.judge.sandbox.callback.StatisticsCallback;
import com.apexcode.judge.sandbox.model.CommandLineArguments;
import com.apexcode.judge.sandbox.model.SandboxExecutionResult;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.StatsCmd;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class DockerJavaSandbox implements JavaSandbox {

    private static final long COMPILE_TIMEOUT_SECONDS = 30L;

    private final SubmissionContainerManager containers;
    private final DockerClient dockerClient;

    @Value("${sandbox.limit.time:5}")
    private Long timeLimit;

    @Override
    public SandboxExecutionResult execute(Long userId, String userCode, List<String> inputList) {
        return containers.withContainer(userCode, containerId -> {
            CompileResult compileResult = compile(containerId);
            if (!compileResult.compiled()) {
                return SandboxExecutionResult.fail(CodeRunStatus.COMPILE_FAILED, compileResult.message());
            }
            return executeCases(inputList, containerId);
        });
    }

    private CompileResult compile(String containerId) {
        String cmdId = createExecCmd(containers.compileCommand(), null, containerId);
        DockerStartResultCallback resultCallback = new DockerStartResultCallback();
        try {
            boolean finished = dockerClient.execStartCmd(cmdId)
                    .exec(resultCallback)
                    .awaitCompletion(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                return new CompileResult(false, "编译超时");
            }
            if (resultCallback.isOutputLimitExceeded()) {
                return new CompileResult(false, CodeRunStatus.OUTPUT_LIMIT.getMsg());
            }
            if (isExecFailed(cmdId)) {
                return new CompileResult(false, StrUtil.blankToDefault(
                        resultCallback.getErrorMessage(), CodeRunStatus.COMPILE_FAILED.getMsg()));
            }
            return new CompileResult(true, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("编译代码被中断", e);
        }
    }

    private SandboxExecutionResult executeCases(List<String> inputList, String containerId) {
        List<String> outList = new ArrayList<>();
        long maxMemory = 0L;
        long maxUseTime = 0L;

        for (String inputArgs : inputList) {
            String cmdId = createExecCmd(new String[]{"java", "-cp", "/tmp", "Solution"}, inputArgs, containerId);
            StopWatch stopWatch = new StopWatch();
            StatsCmd statsCmd = dockerClient.statsCmd(containerId);
            StatisticsCallback statisticsCallback = statsCmd.exec(new StatisticsCallback());
            DockerStartResultCallback resultCallback = new DockerStartResultCallback();
            stopWatch.start();
            try {
                boolean finished = dockerClient.execStartCmd(cmdId)
                        .exec(resultCallback)
                        .awaitCompletion(timeLimit, TimeUnit.SECONDS);
                if (!finished) {
                    return SandboxExecutionResult.fail(CodeRunStatus.OUT_OF_TIME);
                }
                if (resultCallback.isOutputLimitExceeded()) {
                    return SandboxExecutionResult.fail(CodeRunStatus.OUTPUT_LIMIT);
                }
                if (isExecFailed(cmdId)) {
                    return SandboxExecutionResult.fail(CodeRunStatus.NOT_ALL_PASSED);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("执行代码被中断", e);
            } finally {
                stopWatch.stop();
                statsCmd.close();
            }

            maxUseTime = Math.max(stopWatch.getLastTaskTimeMillis(), maxUseTime);
            maxMemory = Math.max(statisticsCallback.getMaxMemory(), maxMemory);
            outList.add(resultCallback.getMessage().trim());
        }
        return SandboxExecutionResult.success(CodeRunStatus.SUCCEED, outList, maxMemory, maxUseTime);
    }

    private boolean isExecFailed(String execId) {
        var state = dockerClient.inspectExecCmd(execId).exec();
        return !Boolean.FALSE.equals(state.isRunning()) || !Long.valueOf(0).equals(state.getExitCodeLong());
    }

    private String createExecCmd(String[] javaCmdArr, String inputArgs, String containerId) {
        if (!StrUtil.isEmpty(inputArgs)) {
            String[] inputArray = CommandLineArguments.parse(inputArgs);
            String[] command = new String[javaCmdArr.length + inputArray.length];
            System.arraycopy(javaCmdArr, 0, command, 0, javaCmdArr.length);
            System.arraycopy(inputArray, 0, command, javaCmdArr.length, inputArray.length);
            javaCmdArr = command;
        }
        ExecCreateCmdResponse cmdResponse = dockerClient.execCreateCmd(containerId)
                .withCmd(javaCmdArr)
                .withAttachStderr(true)
                .withAttachStdin(false)
                .withAttachStdout(true)
                .exec();
        return cmdResponse.getId();
    }

    private record CompileResult(boolean compiled, String message) {}
}
