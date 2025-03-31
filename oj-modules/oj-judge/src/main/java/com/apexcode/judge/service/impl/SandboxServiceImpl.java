package com.apexcode.judge.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.date.StopWatch;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.common.core.enums.JudgeConstants;
import com.apexcode.judge.callback.DockerStartResultCallback;
import com.apexcode.judge.callback.StatisticsCallback;
import com.apexcode.judge.domain.CompileResult;
import com.apexcode.judge.domain.SandBoxExecuteResult;
import com.apexcode.judge.service.ISandboxService;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.*;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.Image;
import com.github.dockerjava.api.model.Volume;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientBuilder;
import com.github.dockerjava.netty.NettyDockerCmdExecFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @ClassName SandboxServiceImpl
 * @Description 实现代码沙箱服务，通过 Docker 容器编译和运行用户提交的 Java 代码。
 * @Author ZJX
 * @Date 2025/3/31 16:33
 * @Version 1.0
 **/

@Service
@Slf4j
public class SandboxServiceImpl implements ISandboxService {

    @Value("${sandbox.docker.host:tcp://localhost:2375}")
    private String dockerHost;

    @Value("${sandbox.limit.memory:100000000}")
    private Long memoryLimit;

    @Value("${sandbox.limit.memory-swap:100000000}")
    private Long memorySwapLimit;

    @Value("${sandbox.limit.cpu:1}")
    private Long cpuLimit;

    @Value("${sandbox.limit.time:5}")
    private Long timeLimit;

    private DockerClient dockerClient;

    private String containerId;

    private String userCodeDir;

    private String userCodeFileName;

    /**
     * 编译并执行用户提交的 Java 代码。
     *
     * @param userId   用户 ID，用于标识代码所属用户
     * @param userCode 用户提交的 Java 代码字符串
     * @param inputList 输入用例列表，每个用例用于测试代码
     * @return SandBoxExecuteResult 执行结果，包含状态、输出、资源使用信息等
     */
    @Override
    public SandBoxExecuteResult exeJavaCode(Long userId, String userCode, List<String> inputList) {
        createUserCodeFile(userId, userCode);
        initDockerSanBox();

        // 编译代码
        CompileResult compileResult = compileCodeByDocker();
        if (!compileResult.isCompiled()) {
            deleteContainer();
            deleteUserCodeFile();
            return SandBoxExecuteResult.fail(CodeRunStatus.COMPILE_FAILED, compileResult.getExeMessage());
        }

        // 执行代码
        return executeJavaCodeByDocker(inputList);
    }

    /**
     * 创建并保存用户提交的 Java 代码到本地文件系统。
     *
     * @param userId   用户 ID，用于生成唯一目录
     * @param userCode 用户提交的 Java 代码字符串
     */
    private void createUserCodeFile(Long userId, String userCode) {
        String examCodeDir = System.getProperty("user.dir") + File.separator + JudgeConstants.EXAM_CODE_DIR;
        if (!FileUtil.exist(examCodeDir)) {
            FileUtil.mkdir(examCodeDir); // 创建存放用户代码的目录
        }
        String time = LocalDateTimeUtil.format(LocalDateTime.now(), DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        // 拼接用户代码文件路径
        userCodeDir = examCodeDir + File.separator + userId + Constants.UNDERLINE_SEPARATOR + time;
        userCodeFileName = userCodeDir + File.separator + JudgeConstants.USER_CODE_JAVA_CLASS_NAME;
        FileUtil.writeString(userCode, userCodeFileName, Constants.UTF8);
    }

    /**
     * 初始化 Docker 沙箱环境，包括配置客户端、拉取镜像和创建/启动容器。
     */
    private void initDockerSanBox() {
        DefaultDockerClientConfig clientConfig = DefaultDockerClientConfig.createDefaultConfigBuilder()
                .withDockerHost(dockerHost)
                .build();
        dockerClient = DockerClientBuilder
                .getInstance(clientConfig)
                .withDockerCmdExecFactory(new NettyDockerCmdExecFactory())
                .build();
        // 拉取 Java 运行时镜像
        pullJavaEnvImage();
        // 创建容器并设置资源限制和权限
        HostConfig hostConfig = getHostConfig();
        CreateContainerCmd containerCmd = dockerClient
                .createContainerCmd(JudgeConstants.JAVA_ENV_IMAGE)
                .withName(JudgeConstants.JAVA_CONTAINER_NAME);
        CreateContainerResponse createContainerResponse = containerCmd
                .withHostConfig(hostConfig)
                .withAttachStderr(true)
                .withAttachStdout(true)
                .withTty(true)
                .exec();
        // 记录容器 ID
        containerId = createContainerResponse.getId();
        // 启动容器
        dockerClient.startContainerCmd(containerId).exec();
    }

    /**
     * 拉取 Java 运行时镜像，如果已存在则跳过。
     */
    private void pullJavaEnvImage() {
        ListImagesCmd listImagesCmd = dockerClient.listImagesCmd();
        List<Image> imageList = listImagesCmd.exec();
        for (Image image : imageList) {
            String[] repoTags = image.getRepoTags();
            if (repoTags != null && repoTags.length > 0 && JudgeConstants.JAVA_ENV_IMAGE.equals(repoTags[0])) {
                return;
            }
        }
        PullImageCmd pullImageCmd = dockerClient.pullImageCmd(JudgeConstants.JAVA_ENV_IMAGE);
        try {
            pullImageCmd.exec(new PullImageResultCallback()).awaitCompletion();
        } catch (InterruptedException e) {
            throw new RuntimeException("拉取镜像失败", e);
        }
    }

    /**
     * 配置 Docker 容器的资源限制和权限。
     *
     * @return HostConfig 配置对象
     */
    private HostConfig getHostConfig() {
        HostConfig hostConfig = new HostConfig();
        // 设置挂载目录，将用户代码路径映射到容器
        hostConfig.setBinds(new Bind(userCodeDir, new Volume(JudgeConstants.DOCKER_USER_CODE_DIR)));
        // 限制 Docker 容器资源
        hostConfig.withMemory(memoryLimit);
        hostConfig.withMemorySwap(memorySwapLimit);
        hostConfig.withCpuCount(cpuLimit);
        hostConfig.withNetworkMode("none");  // 禁用网络
        hostConfig.withReadonlyRootfs(true); // 禁止在根目录写文件
        return hostConfig;
    }

    /**
     * 在 Docker 容器中编译 Java 代码。
     *
     * @return CompileResult 编译结果，包含是否成功和错误信息
     */
    private CompileResult compileCodeByDocker() {
        String cmdId = createExecCmd(JudgeConstants.DOCKER_JAVAC_CMD, null, containerId);
        DockerStartResultCallback resultCallback = new DockerStartResultCallback();
        CompileResult compileResult = new CompileResult();
        try {
            dockerClient.execStartCmd(cmdId)
                    .exec(resultCallback)
                    .awaitCompletion();
            if (CodeRunStatus.FAILED.equals(resultCallback.getCodeRunStatus())) {
                compileResult.setCompiled(false);
                compileResult.setExeMessage(resultCallback.getErrorMessage());
            } else {
                compileResult.setCompiled(true);
            }
            return compileResult;
        } catch (InterruptedException e) {
            throw new RuntimeException("编译代码失败", e);
        }
    }

    /**
     * 在 Docker 容器中执行编译后的 Java 代码，处理多个输入用例。
     *
     * @param inputList 输入用例列表
     * @return SandBoxExecuteResult 执行结果，包含状态、输出、资源使用信息等
     */
    private SandBoxExecuteResult executeJavaCodeByDocker(List<String> inputList) {
        List<String> outList = new ArrayList<>(); // 记录输出结果
        long maxMemory = 0L;  // 最大占用内存
        long maxUseTime = 0L; // 最大运行时间
        // 执行用户代码
        for (String inputArgs : inputList) {
            String cmdId = createExecCmd(JudgeConstants.DOCKER_JAVA_EXEC_CMD, inputArgs, containerId);
            // 执行代码并开始计时
            StopWatch stopWatch = new StopWatch();
            // 启动资源监控
            StatsCmd statsCmd = dockerClient.statsCmd(containerId);
            StatisticsCallback statisticsCallback = statsCmd.exec(new StatisticsCallback());
            stopWatch.start();
            DockerStartResultCallback resultCallback = new DockerStartResultCallback();
            try {
                dockerClient.execStartCmd(cmdId)
                        .exec(resultCallback)
                        .awaitCompletion(timeLimit, TimeUnit.SECONDS);
                if (CodeRunStatus.FAILED.equals(resultCallback.getCodeRunStatus())) {
                    // 未通过所有用例返回失败结果
                    return SandBoxExecuteResult.fail(CodeRunStatus.NOT_ALL_PASSED);
                }
            } catch (InterruptedException e) {
                throw new RuntimeException("执行代码失败", e);
            }
            stopWatch.stop();  // 结束时间统计
            statsCmd.close();  // 结束资源监控
            long userTime = stopWatch.getLastTaskTimeMillis(); // 执行耗时
            maxUseTime = Math.max(userTime, maxUseTime);       // 记录最大执行时间
            Long memory = statisticsCallback.getMaxMemory();
            if (memory != null) {
                maxMemory = Math.max(maxMemory, statisticsCallback.getMaxMemory()); // 记录最大内存使用
            }
            outList.add(resultCallback.getMessage().trim());   // 记录输出结果
        }
        deleteContainer(); // 删除容器
        deleteUserCodeFile(); // 清理文件

        return getSanBoxResult(inputList, outList, maxMemory, maxUseTime); // 封装结果
    }

    /**
     * 创建并返回 Docker 容器中的执行命令 ID。
     *
     * @param javaCmdArr 命令数组（如编译或运行命令）
     * @param inputArgs  输入参数（可为 null）
     * @param containerId 容器 ID
     * @return String 执行命令的 ID
     */
    private String createExecCmd(String[] javaCmdArr, String inputArgs, String containerId) {
        if (!StrUtil.isEmpty(inputArgs)) {
            // 当输入参数不为空时，拼接入参
            String[] inputArray = inputArgs.split(" "); // 分割输入参数
            javaCmdArr = ArrayUtil.append(JudgeConstants.DOCKER_JAVA_EXEC_CMD, inputArray);
        }
        ExecCreateCmdResponse cmdResponse = dockerClient.execCreateCmd(containerId)
                .withCmd(javaCmdArr)
                .withAttachStderr(true)
                .withAttachStdin(true)
                .withAttachStdout(true)
                .exec();
        return cmdResponse.getId();
    }

    /**
     * 封装并返回沙箱执行结果。
     *
     * @param inputList 输入用例列表
     * @param outList 输出结果列表
     * @param maxMemory 最大内存使用量
     * @param maxUseTime 最大运行时间
     * @return SandBoxExecuteResult 执行结果
     */
    private SandBoxExecuteResult getSanBoxResult(List<String> inputList, List<String> outList,
                                                 long maxMemory, long maxUseTime) {
        if (inputList.size() != outList.size()) {
            // 输入用例数量不等于输出结果数量，执行异常
            return SandBoxExecuteResult.fail(CodeRunStatus.NOT_ALL_PASSED, outList, maxMemory, maxUseTime);
        }
        return SandBoxExecuteResult.success(CodeRunStatus.SUCCEED, outList, maxMemory, maxUseTime);
    }

    /**
     * 删除 Docker 容器并关闭客户端连接。
     */
    private void deleteContainer() {
        // 执行完成后删除容器
        dockerClient.stopContainerCmd(containerId).exec();
        dockerClient.removeContainerCmd(containerId).exec();
        // 断开与 Docker 的连接
        try {
            dockerClient.close();
        } catch (IOException e) {
            throw new RuntimeException("删除容器失败", e);
        }
    }

    /**
     * 删除本地用户代码文件和目录。
     */
    private void deleteUserCodeFile() {
        FileUtil.del(userCodeDir);
    }

}