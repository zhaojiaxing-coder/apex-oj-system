package com.apexcode.judge.service.impl;

import cn.hutool.core.date.StopWatch;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.constants.JudgeConstants;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class SandboxPoolServiceImpl implements ISandboxPoolService {

    /**
     * javac 的兜底超时；用户代码本身没有执行时间上限，编译阶段也需要防挂死。
     */
    private static final long COMPILE_TIMEOUT_SECONDS = 30L;

    @Autowired
    private DockerSandBoxPool sandBoxPool;

    @Autowired
    private DockerClient dockerClient;

    @Value("${sandbox.limit.time:5}")
    private Long timeLimit;

    @Override
    public SandBoxExecuteResult exeJavaCode(Long userId, String userCode, List<String> inputList) {
        // 容器与代码路径只在本请求内有效：该 Service 是单例，不能把它们放成员变量
        String containerId = sandBoxPool.getContainer();
        String userCodeFileName = createUserCodeFile(userCode, containerId);
        try {
            CompileResult compileResult = compileCodeByDocker(containerId);
            if (!compileResult.isCompiled()) {
                return SandBoxExecuteResult.fail(CodeRunStatus.COMPILE_FAILED, compileResult.getExeMessage());
            }
            return executeJavaCodeByDocker(inputList, containerId);
        } catch (RuntimeException e) {
            log.error("判题沙箱执行失败, userId={}", userId, e);
            throw e;
        } finally {
            // 先清理代码文件，再归还容器，避免下一个请求读到上一份代码
            deleteUserCodeFile(userCodeFileName);
            sandBoxPool.returnContainer(containerId);
        }
    }

    private String createUserCodeFile(String userCode, String containerId) {
        String codeDir = sandBoxPool.getCodeDir(containerId);
        String userCodeFileName = codeDir + File.separator + JudgeConstants.USER_CODE_JAVA_CLASS_NAME;
        FileUtil.del(userCodeFileName);
        FileUtil.writeString(userCode, userCodeFileName, Constants.UTF8);
        return userCodeFileName;
    }

    private CompileResult compileCodeByDocker(String containerId) {
        String cmdId = createExecCmd(JudgeConstants.DOCKER_JAVAC_CMD, null, containerId);
        DockerStartResultCallback resultCallback = new DockerStartResultCallback();
        CompileResult compileResult = new CompileResult();
        try {
            boolean finished = dockerClient.execStartCmd(cmdId)
                    .exec(resultCallback)
                    .awaitCompletion(COMPILE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                sandBoxPool.discardContainer(containerId);
                compileResult.setCompiled(false);
                compileResult.setExeMessage("编译超时");
                return compileResult;
            }
            if (resultCallback.isOutputLimitExceeded() || isExecFailed(cmdId)) {
                compileResult.setCompiled(false);
                compileResult.setExeMessage(resultCallback.isOutputLimitExceeded()
                        ? CodeRunStatus.OUTPUT_LIMIT.getMsg() : resultCallback.getErrorMessage());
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
            String cmdId = createExecCmd(JudgeConstants.DOCKER_JAVA_EXEC_CMD, inputArgs, containerId);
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
                    sandBoxPool.discardContainer(containerId);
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
            Long memory = statisticsCallback.getMaxMemory();
            if (memory != null) {
                maxMemory = Math.max(memory, maxMemory);
            }
            // 用户程序正常退出但没有任何 stdout 时 message 为 null，直接 trim 会 NPE
            String out = resultCallback.getMessage();
            outList.add(out == null ? "" : out.trim());
        }

        return getSanBoxResult(inputList, outList, maxMemory, maxUseTime);
    }

    private boolean isExecFailed(String execId) {
        Integer exitCode = dockerClient.inspectExecCmd(execId).exec().getExitCode();
        return exitCode != null && exitCode != 0;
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
                .withAttachStdin(true)
                .withAttachStdout(true)
                .exec();
        return cmdResponse.getId();
    }

    private SandBoxExecuteResult getSanBoxResult(List<String> inputList, List<String> outList,
                                                 long maxMemory, long maxUseTime) {
        if (inputList.size() != outList.size()) {
            return SandBoxExecuteResult.fail(CodeRunStatus.NOT_ALL_PASSED, outList, maxMemory, maxUseTime);
        }
        return SandBoxExecuteResult.success(CodeRunStatus.SUCCEED, outList, maxMemory, maxUseTime);
    }

    private void deleteUserCodeFile(String userCodeFileName) {
        FileUtil.del(userCodeFileName);
    }
}
