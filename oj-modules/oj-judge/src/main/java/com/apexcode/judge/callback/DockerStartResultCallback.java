package com.apexcode.judge.callback;


import cn.hutool.core.util.StrUtil;

import com.apexcode.common.core.enums.CodeRunStatus;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.StreamType;
import com.github.dockerjava.core.command.ExecStartResultCallback;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Getter
@Setter
@Slf4j
public class DockerStartResultCallback extends ExecStartResultCallback {

    public static final int DEFAULT_MAX_OUTPUT_BYTES = 64 * 1024;

    private CodeRunStatus codeRunStatus;  //记录执行成功还是失败

    private String errorMessage;

    private String message;

    private int maxOutputBytes = DEFAULT_MAX_OUTPUT_BYTES;

    private int outputBytes;

    private boolean outputLimitExceeded;

    @Override
    public void onNext(Frame frame) {
        StreamType streamType = frame.getStreamType();
        byte[] payload = frame.getPayload();
        if (payload == null) {
            return;
        }
        if (outputBytes + payload.length > maxOutputBytes) {
            outputLimitExceeded = true;
            codeRunStatus = CodeRunStatus.OUTPUT_LIMIT;
            return;
        }
        outputBytes += payload.length;
        if (StreamType.STDERR.equals(streamType)) {
            if (StrUtil.isEmpty(errorMessage)) {
                errorMessage = new String(frame.getPayload());
            } else {
                errorMessage = errorMessage + new String(frame.getPayload());
            }
        } else {
            String msgTmp = new String(frame.getPayload());
            // stdout 会按缓冲区切成多个 Frame，必须累加；直接赋值只保留最后一帧，
            // 多行输出的正确程序会被判成 NOT_ALL_PASSED（与 STDERR 分支保持同一写法）
            if (StrUtil.isNotEmpty(msgTmp)) {
                if (StrUtil.isEmpty(message)) {
                    message = msgTmp;
                } else {
                    message = message + msgTmp;
                }
            }
        }
        super.onNext(frame);
    }
}
