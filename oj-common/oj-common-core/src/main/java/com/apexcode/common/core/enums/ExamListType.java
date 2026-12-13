package com.apexcode.common.core.enums;

import lombok.Getter;

@Getter
public enum ExamListType {

    UNFINISHED(0),

    HISTORY(1),

    MINE(2);

    private final Integer value;

    ExamListType(Integer value) {
        this.value = value;
    }
}
