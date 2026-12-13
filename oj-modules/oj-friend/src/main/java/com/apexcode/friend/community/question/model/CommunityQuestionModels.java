package com.apexcode.friend.community.question.model;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public final class CommunityQuestionModels {
    private CommunityQuestionModels() { }

    @Getter
    @Setter
    public static class AskRequest {
        private String content;
    }

    @Getter
    @Setter
    public static class OwnQuestionView {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long questionId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long examId;
        private String examTitle;
        private String content;
        private String privateAnswer;
        private String publicClarification;
        private String status;
        private LocalDateTime createTime;
        private LocalDateTime answerTime;
    }

    @Getter
    @Setter
    public static class ClarificationView {
        private String content;
        private LocalDateTime answerTime;
    }
}
