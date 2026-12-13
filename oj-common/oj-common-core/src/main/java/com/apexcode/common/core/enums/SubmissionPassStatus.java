package com.apexcode.common.core.enums;

import lombok.Getter;

/** 兼容判题结果的 pass 数字字段。更细的原因由提交历史的 status 描述。 */
@Getter
public enum SubmissionPassStatus {
    FAILED(0),
    PASSED(1),
    NOT_SUBMITTED(2),
    JUDGING(3);

    private final Integer value;

    SubmissionPassStatus(Integer value) {
        this.value = value;
    }
}
