package com.apexcode.friend.learning.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateProgressRequest {
    private Long collectionId;
    private Long questionId;
    private Integer status;

    /** 外部仍按数字收发，未记录时由查询默认到未开始。 */
    public enum Progress {
        NOT_STARTED(0), IN_PROGRESS(1), COMPLETED(2);

        private final int code;

        Progress(int code) {
            this.code = code;
        }

        public boolean matches(int value) {
            return code == value;
        }

        public static boolean supports(Integer value) {
            if (value == null) return false;
            for (Progress progress : values()) {
                if (progress.matches(value)) return true;
            }
            return false;
        }
    }
}
