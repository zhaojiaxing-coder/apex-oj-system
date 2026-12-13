package com.apexcode.judge.sandbox.service;

import com.apexcode.common.core.constants.JudgeConstants;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.PullImageResultCallback;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.AccessMode;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.Capability;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.Volume;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/** 复用并发名额，每份提交独占源码和容器。 */
@Slf4j
public class SubmissionContainerManager {
    private static final int SLOT_TIMEOUT_SECONDS = 30;
    private static final int IMAGE_PULL_TIMEOUT_MINUTES = 5;

    private final DockerClient dockerClient;
    private final String sandboxImage;
    private final String containerDir;
    private final long memoryLimit;
    private final long memorySwapLimit;
    private final long cpuLimit;
    private final String containerNamePrefix;
    private final Semaphore slots;
    private final MeterRegistry metrics;

    public SubmissionContainerManager(DockerClient dockerClient, String sandboxImage, String volumeDir,
                             long memoryLimit, long memorySwapLimit, long cpuLimit,
                             int poolSize, String containerNamePrefix, MeterRegistry metrics) {
        if (poolSize < 1 || cpuLimit < 1 || memoryLimit < 1) {
            throw new IllegalArgumentException("沙箱并发数、CPU 和内存上限必须为正数");
        }
        this.dockerClient = dockerClient;
        this.sandboxImage = sandboxImage;
        this.containerDir = volumeDir;
        this.memoryLimit = memoryLimit;
        this.memorySwapLimit = memorySwapLimit;
        this.cpuLimit = cpuLimit;
        this.slots = new Semaphore(poolSize, true);
        this.metrics = metrics;
        metrics.gauge("apex.sandbox.slots.available", slots, Semaphore::availablePermits);
        this.containerNamePrefix = containerNamePrefix;
    }

    public void ensureImageAvailable() {
        try {
            dockerClient.inspectImageCmd(sandboxImage).exec();
        } catch (NotFoundException missing) {
            try (var pull = new PullImageResultCallback()) {
                if (!dockerClient.pullImageCmd(sandboxImage).exec(pull).awaitCompletion(IMAGE_PULL_TIMEOUT_MINUTES, TimeUnit.MINUTES)) {
                    throw new IllegalStateException("判题镜像拉取超时");
                }
                dockerClient.inspectImageCmd(sandboxImage).exec();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("判题镜像拉取被中断", e);
            } catch (IOException e) {
                throw new IllegalStateException("关闭镜像拉取连接失败", e);
            }
        }
    }

    public String[] compileCommand() {
        return new String[]{"javac", "-encoding", "UTF-8", "-d", "/tmp",
                containerDir + "/" + JudgeConstants.USER_CODE_JAVA_CLASS_NAME};
    }

    public <T> T withContainer(String code, Function<String, T> execute) {
        long waitStarted = System.nanoTime();
        try {
            if (!slots.tryAcquire(SLOT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("判题沙箱繁忙，请稍后重试");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("等待判题名额被中断", e);
        }
        metrics.timer("apex.sandbox.acquire.wait").record(System.nanoTime() - waitStarted, TimeUnit.NANOSECONDS);
        try {
            Path root = Files.createDirectories(Path.of(JudgeConstants.CODE_DIR_POOL).toAbsolutePath());
            Path dir = Files.createTempDirectory(root, "submit-");
            Path source = dir.resolve(JudgeConstants.USER_CODE_JAVA_CLASS_NAME);
            try {
                Files.writeString(source, code);
                // 容器以非 root 用户运行，需要能穿过并读取只读挂载的临时目录。
                if (!dir.toFile().setReadable(true, false) || !dir.toFile().setExecutable(true, false)
                        || !source.toFile().setReadable(true, false)) {
                    throw new IOException("无法设置判题目录的读取权限");
                }
                return runOnce(dir, execute);
            } finally {
                Files.deleteIfExists(source);
                Files.deleteIfExists(dir);
            }
        } catch (IOException e) {
            throw new IllegalStateException("判题临时文件处理失败", e);
        } finally {
            slots.release();
        }
    }

    private <T> T runOnce(Path sourceDir, Function<String, T> execute) {
        HostConfig config = new HostConfig()
                .withBinds(new Bind(sourceDir.toString(), new Volume(containerDir), AccessMode.ro))
                .withTmpFs(Map.of("/tmp", "rw,nosuid,nodev,size=32m,mode=1777"))
                .withMemory(memoryLimit).withMemorySwap(memorySwapLimit)
                .withNanoCPUs(Math.multiplyExact(cpuLimit, 1_000_000_000L))
                .withNetworkMode("none").withReadonlyRootfs(true)
                .withCapDrop(Capability.ALL).withSecurityOpts(List.of("no-new-privileges:true"))
                .withPidsLimit(128L).withAutoRemove(true);
        String id = dockerClient.createContainerCmd(sandboxImage)
                .withName(containerNamePrefix + "-" + UUID.randomUUID())
                .withHostConfig(config).withUser("65534:65534")
                .withCmd("sleep", "7200").withTty(false).exec().getId();
        try {
            dockerClient.startContainerCmd(id).exec();
            return execute.apply(id);
        } finally {
            try {
                dockerClient.removeContainerCmd(id).withForce(true).withRemoveVolumes(true).exec();
            } catch (NotFoundException ignored) {
                // 容器退出后 Docker 已自动移除。
            } catch (RuntimeException e) {
                log.warn("移除判题容器失败 id={}", id, e);
            }
        }
    }
}
