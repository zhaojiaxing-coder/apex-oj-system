package com.apexcode.system.community.model;

import lombok.Getter;
import lombok.Setter;

/** 行锁查询只加载当前操作的必要字段，不把正文带到审计和通知中。 */
public final class CommunityModerationRecords {
    private CommunityModerationRecords() { }

    @Getter
    @Setter
    public static class ReportRecord {
        private long reportId;
        private long reporterId;
        private String targetType;
        private long targetId;
        private String status;
    }

    @Getter
    @Setter
    public static class PostRecord {
        private long postId;
        private long authorId;
        private String status;
        private boolean locked;
        private boolean pinned;
        private boolean featured;
    }

    @Getter
    @Setter
    public static class CommentRecord {
        private long commentId;
        private long authorId;
        private String status;
    }

    @Getter
    @Setter
    public static class QuestionRecord {
        private long questionId;
        private long askerId;
        private long examId;
        private String status;
    }
}
