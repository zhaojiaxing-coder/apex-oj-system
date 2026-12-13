package com.apexcode.common.core.enums;

import lombok.Getter;

@Getter
public enum UserStatus {
    BLOCKED(0),
    ACTIVE(1);

    private final Integer value;

    UserStatus(Integer value) {
        this.value = value;
    }
}
