package com.apexcode.friend.submission.model;

import com.apexcode.api.domain.SubmissionStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public final class SubmissionRequests {
    private SubmissionRequests() {}

    @Getter
    @Setter
    public static class SubmitCodeRequest {

        private Long examId;  //可选

        private Long questionId;

        private Integer programType;  // ProgramType

        private String userCode;
    }

    @Getter
    @Setter
    public static class SubmissionHistoryQuery {
        private static final int DEFAULT_PAGE_SIZE = 20;
        private static final int MAX_PAGE_SIZE = 100;

        private Integer pageNum = 1;
        private Integer pageSize = DEFAULT_PAGE_SIZE;
        private Long questionId;
        private Long examId;
        private String status;
        private LocalDateTime fromTime;
        private LocalDateTime toTime;

        public int safePageNum() { return pageNum == null || pageNum < 1 ? 1 : pageNum; }
        public int safePageSize() {
            return pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        }

        public String safeStatus() {
            return SubmissionStatus.filterValue(status);
        }
    }
}
