package com.apexcode.judge.service.impl;

import cn.hutool.core.date.StopWatch;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.callback.DockerStartResultCallback;
import com.apexcode.judge.callback.StatisticsCallback;
import com.apexcode.judge.config.DockerSandBoxPool;
import com.apexcode.judge.domain.CompileResult;
import com.apexcode.judge.domain.CommandLineArguments;
import com.apexcode.judge.domain.SandBoxExecuteResult;
import com.apexcode.judge.service.ISandboxPoolService;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.command.StatsCmd;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class SandboxPoolServiceImpl implements ISandboxPoolService {

    private static final long COMPILE_TIMEOUT_SECONDS = 30L;

    @Autowired
    private DockerSandBoxPool sandBoxPool;

    @Autowired
    private DockerClient dockerClient;

    @Value("${sandbox.limit.time:5}")
    private Long timeLimit;

    @Override
    public SandBoxExecuteResult exeJavaCode(Long userId, String userCode, List<String> inputList) {
        return sandBoxPool.withContainer(userCode, containerId -> {
            CompileResult compileResult = compileCodeByDocker(containerId);
            if (!compileResult.isCompiled()) {
                return SandBoxExecuteResult.fail(CodeRunStatus.COMPILE_FAILED, compileResult.getExeMessage());
            }
            return executeJavaCodeByDocker(inputList, containerId);
        });
    }

    private CompileResult compileCodeByDocker(String containerId) {
        String cmdId = createExecCmd(sandBoxPool.compileCommand(), null, containerId);
        DockerStartResultCallback resultCallback = new DockerStartResultCallback();
        CompileResult compileResult = new CompileResult();
        try {
            boolean finished = dockerClient.execStartCmd(cmdId)
                    .exec(resultCallback)
                    .awaitCompletion(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                compileResult.setCompiled(false);
                compileResult.setExeMessage("编译超时");
                return compileResult;
            }
            if (resultCallback.isOutputLimitExceeded() || isExecFailed(cmdId)) {
                compileResult.setCompiled(false);
                compileResult.setExeMessage(resultCallback.isOutputLimitExceeded()
                        ? CodeRunStatus.OUTPUT_LIMIT.getMsg() : StrUtil.blankToDefault(resultCallback.getErrorMessage(), CodeRunStatus.COMPILE_FAILED.getMsg()));
            } else {
                compileResult.setCompiled(true);
            }
            return compileResult;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("编译代码被中断", e);
        }
    }

    private SandBoxExecuteResult executeJavaCodeByDocker(List<String> inputList, String containerId) {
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
                    return SandBoxExecuteResult.fail(CodeRunStatus.OUT_OF_TIME);
                }
                if (resultCallback.isOutputLimitExceeded()) {
                    return SandBoxExecuteResult.fail(CodeRunStatus.OUTPUT_LIMIT);
                }
                if (isExecFailed(cmdId)) {
                    return SandBoxExecuteResult.fail(CodeRunStatus.NOT_ALL_PASSED);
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
        return SandBoxExecuteResult.success(CodeRunStatus.SUCCEED, outList, maxMemory, maxUseTime);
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
}
