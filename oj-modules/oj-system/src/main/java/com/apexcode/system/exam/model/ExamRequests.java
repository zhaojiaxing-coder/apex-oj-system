package com.apexcode.system.exam.model;

import com.apexcode.common.core.domain.PageQueryDTO;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;

public final class ExamRequests {
    private ExamRequests() {}

    @Getter
    @Setter
    @Schema(name = "ExamAddDTO")
    public static class CreateExamRequest {

        private String title;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime startTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        private LocalDateTime endTime;
    }

    @Getter
    @Setter
    @Schema(name = "ExamEditDTO")
    public static class UpdateExamRequest extends CreateExamRequest {

        private Long examId;
    }

    @Getter
    @Setter
    @Schema(name = "ExamQuestionAddDTO")
    public static class AddExamQuestionsRequest {

        private Long examId;

        private LinkedHashSet<Long> questionIdSet;
    }

    @Getter
    @Setter
    @Schema(name = "ExamQueryDTO")
    public static class ExamListQuery extends PageQueryDTO {

        private String title;

        private String startTime;

        private String endTime;
    }
}
