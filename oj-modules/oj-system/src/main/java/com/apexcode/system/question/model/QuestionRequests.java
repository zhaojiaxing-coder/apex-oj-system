package com.apexcode.system.question.model;

import com.apexcode.common.core.domain.PageQueryDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

public final class QuestionRequests {
    private QuestionRequests() {}

    @Getter
    @Setter
    @Schema(name = "QuestionAddDTO")
    public static class CreateQuestionRequest {

        private String title;

        private Integer difficulty;

        private Long timeLimit;

        private Long spaceLimit;

        private String content;

        private String questionCase;

        private String defaultCode;

        private String mainFuc;
    }

    @Getter
    @Setter
    @Schema(name = "QuestionEditDTO")
    public static class UpdateQuestionRequest extends CreateQuestionRequest {

        private Long questionId;
    }

    @Getter
    @Setter
    @Schema(name = "QuestionQueryDTO")
    public static class QuestionListQuery extends PageQueryDTO {

        private Integer difficulty;

        private String title;

        private String excludeIdStr; // 特殊字符 分割题目

        private Set<Long> excludeIdSet; // 已经添加的题目列表
    }
}
