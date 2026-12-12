package com.apexcode.judge.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;

/** 判题服务的二次边界校验，避免把客户端提交直接当成可信资源配置。 */
public final class JudgeSubmissionPolicy {

    public static final int MAX_CODE_BYTES = 256 * 1024;
    public static final int MAX_CASES = 100;
    public static final int MAX_CASE_BYTES = 32 * 1024;
    public static final long MAX_TIME_LIMIT_MS = 60_000L;
    public static final long MAX_SPACE_LIMIT_KB = 512 * 1024L;

    private JudgeSubmissionPolicy() {
    }

    public static void validate(String userCode, List<String> inputs, List<String> outputs,
                                Long timeLimit, Long spaceLimit) {
        if (userCode == null || userCode.getBytes(StandardCharsets.UTF_8).length > MAX_CODE_BYTES) {
            throw new IllegalArgumentException("用户代码不能为空且不能超过 256KB");
        }
        if (inputs == null || outputs == null || inputs.isEmpty() || inputs.size() != outputs.size()) {
            throw new IllegalArgumentException("判题用例不能为空且输入输出数量必须一致");
        }
        if (inputs.size() > MAX_CASES) {
            throw new IllegalArgumentException("判题用例数量超过限制");
        }
        for (int i = 0; i < inputs.size(); i++) {
            checkCase(inputs.get(i), "输入", i);
            checkCase(outputs.get(i), "输出", i);
        }
        if (timeLimit == null || timeLimit < 1 || timeLimit > MAX_TIME_LIMIT_MS) {
            throw new IllegalArgumentException("时间限制超出服务端允许范围");
        }
        if (spaceLimit == null || spaceLimit < 1 || spaceLimit > MAX_SPACE_LIMIT_KB) {
            throw new IllegalArgumentException("空间限制超出服务端允许范围");
        }
    }

    private static void checkCase(String value, String label, int index) {
        if (value == null || value.getBytes(StandardCharsets.UTF_8).length > MAX_CASE_BYTES) {
            throw new IllegalArgumentException(label + "用例过大: " + index);
        }
    }

    public static String fingerprint(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((value == null ? "" : value).getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                result.append(String.format("%02x", digest[i]));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JRE 缺少 SHA-256", exception);
        }
    }
}
