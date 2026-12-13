package com.apexcode.judge.sandbox.callback;

import com.apexcode.common.core.enums.CodeRunStatus;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.StreamType;
import com.github.dockerjava.core.command.ExecStartResultCallback;
import lombok.Setter;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/** Docker 帧可能切断一个 UTF-8 字符，收齐字节后再解码。 */
public class DockerStartResultCallback extends ExecStartResultCallback {
    private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
    private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();
    @Setter
    private int maxOutputBytes = 64 * 1024;
    private volatile boolean outputLimitExceeded;

    @Override
    public void onNext(Frame frame) {
        byte[] payload = frame.getPayload();
        if (outputLimitExceeded || payload == null) {
            return;
        }
        if (payload.length > maxOutputBytes - stdout.size() - stderr.size()) {
            outputLimitExceeded = true;
            onComplete();
            return;
        }
        // 父类 onNext 会在 DEBUG 级别打印原始输出。
        var stream = frame.getStreamType() == StreamType.STDERR ? stderr : stdout;
        stream.writeBytes(payload);
    }

    public boolean isOutputLimitExceeded() {
        return outputLimitExceeded;
    }

    public CodeRunStatus getCodeRunStatus() {
        return outputLimitExceeded ? CodeRunStatus.OUTPUT_LIMIT : null;
    }

    public String getMessage() {
        return stdout.toString(StandardCharsets.UTF_8);
    }

    public String getErrorMessage() {
        return stderr.toString(StandardCharsets.UTF_8);
    }
}
