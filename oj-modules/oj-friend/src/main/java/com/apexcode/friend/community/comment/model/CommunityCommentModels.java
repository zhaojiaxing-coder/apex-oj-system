package com.apexcode.friend.community.comment.model;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

public final class CommunityCommentModels {
    private CommunityCommentModels() { }

    @Getter
    @Setter
    public static class CreateRequest {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long parentCommentId;
        private String content;
    }

    @Getter
    @Setter
    public static class CommentView {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long commentId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long parentCommentId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long authorId;
        private String authorName;
        private String authorAvatar;
        private String content;
        private String status;
        private long replyCount;
        private LocalDateTime createTime;
    }
}
