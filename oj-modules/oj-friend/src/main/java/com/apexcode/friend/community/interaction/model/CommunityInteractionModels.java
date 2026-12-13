package com.apexcode.friend.community.interaction.model;

import com.apexcode.common.core.community.CommunityVocabulary.ReportReason;
import com.apexcode.common.core.community.CommunityVocabulary.TargetType;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public final class CommunityInteractionModels {
    private CommunityInteractionModels() { }

    @Getter
    @Setter
    public static class ToggleRequest {
        private Boolean active;
    }

    /** 举报人只看到本人的处理进度，不返回内部审计原因和操作者身份。 */
    @Getter
    @Setter
    public static class ReportReceipt {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long reportId;
        private TargetType targetType;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long targetId;
        private ReportReason reason;
        private String status;
        private LocalDateTime createTime;
        private LocalDateTime resolveTime;
    }

    @Getter
    @Setter
    public static class ReportRequest {
        private TargetType targetType;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long targetId;
        private ReportReason reason;
        private String description;
    }
}
