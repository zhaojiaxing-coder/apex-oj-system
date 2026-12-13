-- 备份数据库后执行一次，创建竞赛社区、互动、治理与裁判澄清表。
-- 本迁移不回填、不修改或删除现有用户、竞赛、报名和收件箱记录。

CREATE TABLE tb_community_post (
    post_id bigint unsigned NOT NULL COMMENT '帖子ID',
    author_id bigint unsigned NOT NULL COMMENT '作者用户ID',
    post_type varchar(32) NOT NULL COMMENT 'DISCUSSION 普通讨论 / CONTEST_REVIEW 赛后复盘',
    category varchar(32) NOT NULL COMMENT 'CommunityVocabulary.Category 名称',
    exam_id bigint unsigned NULL COMMENT '复盘关联竞赛ID，普通讨论为空',
    title varchar(120) NOT NULL,
    content text NOT NULL,
    post_status varchar(16) NOT NULL COMMENT 'VISIBLE / HIDDEN / DELETED',
    is_locked tinyint NOT NULL DEFAULT 0,
    is_pinned tinyint NOT NULL DEFAULT 0,
    is_featured tinyint NOT NULL DEFAULT 0,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (post_id),
    KEY idx_community_post_feed (post_status, is_pinned, is_featured, create_time, post_id),
    KEY idx_community_post_exam (exam_id, post_status, create_time, post_id),
    KEY idx_community_post_author (author_id, post_status, create_time, post_id),
    KEY idx_community_post_category (category, post_status, create_time, post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区帖子';

CREATE TABLE tb_community_post_tag (
    post_id bigint unsigned NOT NULL,
    tag_key varchar(72) COLLATE utf8mb4_bin NOT NULL COMMENT '小写规范化标签键',
    tag_name varchar(24) NOT NULL COMMENT '展示标签',
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (post_id, tag_key),
    KEY idx_community_tag_search (tag_key, post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区标签';

CREATE TABLE tb_community_comment (
    comment_id bigint unsigned NOT NULL COMMENT '评论ID',
    post_id bigint unsigned NOT NULL,
    parent_comment_id bigint unsigned NULL COMMENT '回复的父评论，顶层评论为空',
    author_id bigint unsigned NOT NULL,
    content varchar(2000) NOT NULL,
    comment_status varchar(16) NOT NULL COMMENT 'VISIBLE / HIDDEN / DELETED',
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (comment_id),
    KEY idx_community_comment_page (post_id, parent_comment_id, create_time, comment_id),
    KEY idx_community_comment_activity (post_id, comment_status, create_time),
    KEY idx_community_comment_author (author_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区评论';

CREATE TABLE tb_community_post_like (
    post_id bigint unsigned NOT NULL,
    user_id bigint unsigned NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (post_id, user_id),
    KEY idx_community_like_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区点赞';

CREATE TABLE tb_community_post_favorite (
    post_id bigint unsigned NOT NULL,
    user_id bigint unsigned NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (post_id, user_id),
    KEY idx_community_favorite_user (user_id, create_time, post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区收藏';

CREATE TABLE tb_community_post_subscription (
    post_id bigint unsigned NOT NULL,
    user_id bigint unsigned NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (post_id, user_id),
    KEY idx_community_subscription_user (user_id, create_time, post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区帖子订阅';

CREATE TABLE tb_community_report (
    report_id bigint unsigned NOT NULL,
    reporter_id bigint unsigned NOT NULL,
    target_type varchar(16) NOT NULL COMMENT 'POST / COMMENT',
    target_id bigint unsigned NOT NULL,
    reason_type varchar(24) NOT NULL COMMENT 'CommunityVocabulary.ReportReason 名称',
    description varchar(500) NULL,
    report_status varchar(16) NOT NULL COMMENT 'PENDING / RESOLVED / REJECTED',
    resolution_reason varchar(500) NULL,
    resolver_id bigint unsigned NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    resolve_time datetime(3) NULL,
    PRIMARY KEY (report_id),
    pending_target bigint unsigned GENERATED ALWAYS AS
        (CASE WHEN report_status='PENDING' THEN target_id ELSE NULL END) STORED,
    UNIQUE KEY uk_community_open_report (reporter_id, target_type, pending_target),
    KEY idx_community_reporter_time (reporter_id, create_time, report_id),
    KEY idx_community_report_queue (report_status, create_time, report_id),
    KEY idx_community_report_target (target_type, target_id, report_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区举报';

CREATE TABLE tb_community_user_mute (
    user_id bigint unsigned NOT NULL COMMENT '被禁言用户ID',
    expires_at datetime(3) NULL COMMENT '为空代表无限期',
    reason varchar(500) NOT NULL,
    operator_id bigint unsigned NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区禁言';

CREATE TABLE tb_community_moderation_log (
    log_id bigint unsigned NOT NULL,
    operator_id bigint unsigned NOT NULL,
    action_type varchar(24) NOT NULL COMMENT 'CommunityVocabulary.ModerationAction 名称',
    target_type varchar(16) NOT NULL COMMENT 'POST / COMMENT / USER / QUESTION / REPORT',
    target_id bigint unsigned NOT NULL,
    report_id bigint unsigned NULL,
    reason varchar(500) NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (log_id),
    KEY idx_community_moderation_target (target_type, target_id, create_time, log_id),
    KEY idx_community_moderation_operator (operator_id, create_time),
    KEY idx_community_moderation_time (create_time, log_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛社区管理审计';

CREATE TABLE tb_community_contest_question (
    question_id bigint unsigned NOT NULL,
    exam_id bigint unsigned NOT NULL,
    asker_id bigint unsigned NOT NULL,
    question_content varchar(2000) NOT NULL COMMENT '仅提问者与管理员可读',
    private_answer varchar(2000) NULL COMMENT '仅提问者与管理员可读',
    public_clarification varchar(2000) NULL COMMENT '裁判专门撰写，公开查询只返回此字段',
    question_status varchar(16) NOT NULL COMMENT 'OPEN / ANSWERED',
    answerer_id bigint unsigned NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    answer_time datetime(3) NULL,
    PRIMARY KEY (question_id),
    KEY idx_community_question_user (exam_id, asker_id, create_time, question_id),
    KEY idx_community_question_exam (exam_id, question_status, create_time, question_id),
    KEY idx_community_question_queue (question_status, create_time, question_id),
    KEY idx_community_clarification_list (exam_id, answer_time, question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='竞赛私有提问与公开澄清';
