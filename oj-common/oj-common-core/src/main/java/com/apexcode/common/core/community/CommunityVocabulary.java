package com.apexcode.common.core.community;

/** 社区 API 与持久化共用的稳定业务词汇。数据库字符串由这些枚举的 name() 表示。 */
public final class CommunityVocabulary {
    private CommunityVocabulary() { }

    public enum PostType {
        DISCUSSION("普通讨论"), CONTEST_REVIEW("赛后复盘");
        private final String label;
        PostType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum Category {
        GENERAL("综合交流"), EXPERIENCE("竞赛经验"), STRATEGY("比赛策略"),
        TEAMWORK("队伍协作"), ORGANIZATION("赛事组织");
        private final String label;
        Category(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    public enum PostStatus { VISIBLE, HIDDEN, DELETED }
    public enum CommentStatus { VISIBLE, HIDDEN, DELETED }
    public enum PostListScope { PUBLIC, MINE, FAVORITES, SUBSCRIBED }
    public enum TargetType { POST, COMMENT }
    public enum ReportReason { SPAM, ABUSE, OFF_TOPIC, PRIVACY, OTHER }
    public enum ReportStatus { PENDING, RESOLVED, REJECTED }
    public enum ReportDecision { RESOLVE, REJECT }
    public enum ModerationAction {
        HIDE("隐藏"), RESTORE("恢复"), LOCK("锁定"), UNLOCK("解锁"), PIN("置顶"), UNPIN("取消置顶"),
        FEATURE("设为精华"), UNFEATURE("取消精华"), MUTE("禁言"), UNMUTE("解除禁言"),
        ANSWER_QUESTION("答复提问"), RESOLVE_REPORT("受理举报"), REJECT_REPORT("驳回举报"), NO_ACTION("无操作");

        private final String label;
        ModerationAction(String label) { this.label = label; }
        public String getLabel() { return label; }
    }
    public enum ModerationTarget { POST, COMMENT, USER, QUESTION, REPORT }
    public enum QuestionStatus { OPEN, ANSWERED, ALL }
}
