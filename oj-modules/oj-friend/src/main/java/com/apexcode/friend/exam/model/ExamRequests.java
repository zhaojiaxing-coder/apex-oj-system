package com.apexcode.friend.exam.model;

import com.apexcode.common.core.domain.PageQueryDTO;
import lombok.Getter;
import lombok.Setter;

public final class ExamRequests {
    private ExamRequests() {}

    @Getter
    @Setter
    public static class ExamRegistrationRequest {

        private Long examId;
    }

    @Getter
    @Setter
    public static class ExamListQuery extends PageQueryDTO {

        private String title;

        private String startTime;

        private String endTime;

        private Integer type; // ExamListType
    }
}
