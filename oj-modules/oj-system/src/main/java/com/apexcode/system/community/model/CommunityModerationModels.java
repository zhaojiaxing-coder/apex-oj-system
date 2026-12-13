package com.apexcode.system.community.model;

import com.apexcode.common.core.community.CommunityVocabulary.ModerationAction;
import com.apexcode.common.core.community.CommunityVocabulary.QuestionStatus;
import com.apexcode.common.core.community.CommunityVocabulary.ReportDecision;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public final class CommunityModerationModels {
    private CommunityModerationModels() { }

    @Getter
    @Setter
    public static class PageQuery {
        private int pageNum = 1;
        private int pageSize = 20;
        private QuestionStatus status = QuestionStatus.OPEN;
        private Long examId;
    }

    @Getter
    @Setter
    public static class ReportView {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long reportId;
        @JsonSerialize(using = ToStringSerializer.class)
        private long reporterId;
        private String reporterName;
        private String targetType;
        @JsonSerialize(using = ToStringSerializer.class)
        private long targetId;
        private String targetPreview;
        private String reasonType;
        private String description;
        private String status;
        private LocalDateTime createTime;
    }

    @Getter
    @Setter
    public static class QuestionView {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long questionId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long examId;
        private String examTitle;
        @JsonSerialize(using = ToStringSerializer.class)
        private long askerId;
        private String askerName;
        private String content;
        private String privateAnswer;
        private String publicClarification;
        private String status;
        private LocalDateTime createTime;
        private LocalDateTime answerTime;
    }

    @Getter
    @Setter
    public static class AuditLogView {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long logId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long operatorId;
        private String operatorName;
        private String actionType;
        private String targetType;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long targetId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long reportId;
        private String reason;
        private LocalDateTime createTime;
    }

    @Getter
    @Setter
    public static class ResolveReportRequest {
        private ReportDecision decision;
        private ModerationAction action;
        private String reason;
    }

    @Getter
    @Setter
    public static class ContentActionRequest {
        private ModerationAction action;
        private String reason;
    }

    @Getter
    @Setter
    public static class MuteRequest {
        private LocalDateTime expiresAt;
        private String reason;
    }

    @Getter
    @Setter
    public static class AnswerRequest {
        private String privateAnswer;
        private String publicClarification;
        private String reason;
    }
}
