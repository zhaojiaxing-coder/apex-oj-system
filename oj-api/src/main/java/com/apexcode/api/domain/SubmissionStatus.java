package com.apexcode.api.domain;

import com.apexcode.common.core.enums.CodeRunStatus;
import java.util.Locale;

/** 枚举名就是历史表和对外响应使用的状态值。 */
public enum SubmissionStatus {
    JUDGING, ACCEPTED, WRONG_ANSWER, COMPILE_ERROR,
    TIME_LIMIT_EXCEEDED, MEMORY_LIMIT_EXCEEDED, SYSTEM_ERROR;

    public static SubmissionStatus fromExecution(CodeRunStatus status) {
        return switch (status) {
            case COMPILE_FAILED -> COMPILE_ERROR;
            case OUT_OF_TIME -> TIME_LIMIT_EXCEEDED;
            case OUT_OF_MEMORY -> MEMORY_LIMIT_EXCEEDED;
            case NOT_ALL_PASSED -> WRONG_ANSWER;
            case SUCCEED -> ACCEPTED;
            case null, default -> SYSTEM_ERROR;
        };
    }

    public static String filterValue(String input) {
        if (input == null || input.isBlank()) return null;
        String normalized = input.trim().toUpperCase(Locale.ROOT);
        for (SubmissionStatus status : values()) {
            if (status.name().equals(normalized)) return normalized;
        }
        // 无效过滤条件仍返回空列表，不能退化为全量查询。
        return "INVALID";
    }
}
