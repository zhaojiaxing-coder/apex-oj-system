package com.apexcode.common.core.enums;

import java.util.Objects;

/** 竞赛与题单对外使用相同的发布编码，各自的发布条件由业务规则判断。 */
public enum PublicationStatus {
    DRAFT(0), PUBLISHED(1);

    private final int code;

    PublicationStatus(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }

    public boolean matches(Integer value) {
        return Objects.equals(code, value);
    }

    public static boolean supports(int value) {
        return DRAFT.matches(value) || PUBLISHED.matches(value);
    }
}
