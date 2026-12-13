-- Apex OJ · 初始化表结构
-- 默认库名 apex_oj；如 Nacos 数据源使用其他库名，请同步修改。
-- 主键由 MyBatis-Plus ASSIGN_ID（雪花算法）生成，不使用自增；
-- 不使用外键，表间关系由 ID 逻辑维护。

CREATE DATABASE IF NOT EXISTS apex_oj DEFAULT CHARACTER SET utf8mb4;
USE apex_oj;

CREATE TABLE tb_sys_user (
    user_id bigint unsigned NOT NULL COMMENT '用户ID（主键）',
    user_account varchar(20) NOT NULL COMMENT '账号',
    password varchar(100) NOT NULL COMMENT 'BCrypt 密文（60 字符）',
    nick_name varchar(20) COMMENT '昵称',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY idx_user_account (user_account)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理员账号';


-- 题库管理
-- B端：列表、添加、编辑、删除
-- C端：题库列表、热榜、答题、竞赛答题、竞赛练习

CREATE TABLE tb_question (
    question_id bigint unsigned NOT NULL COMMENT '题目id',
    title varchar(50) NOT NULL COMMENT '题目标题',
    difficulty tinyint NOT NULL COMMENT '题目难度 1:简单 2:中等 3:困难',
    time_limit int NOT NULL COMMENT '时间限制（毫秒）',
    space_limit int NOT NULL COMMENT '空间限制（KB）',
    content varchar(1000) NOT NULL COMMENT '题目内容',
    question_case varchar(1000) COMMENT '题目用例，JSON 数组：[{input, output}]',
    default_code varchar(500) NOT NULL COMMENT '默认代码块',
    main_fuc varchar(500) NOT NULL COMMENT 'main 函数',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目';


-- 竞赛管理
-- B端：列表、新增、编辑、删除、发布、撤销发布
-- C端：列表（未开始、历史）、报名、我的比赛、竞赛答题、竞赛练习、查看排名、我的消息
-- 是否开赛不入库，按 start_time / end_time 实时计算

CREATE TABLE tb_exam (
    exam_id bigint unsigned NOT NULL COMMENT '竞赛id（主键）',
    title varchar(50) NOT NULL COMMENT '竞赛标题',
    start_time datetime NOT NULL COMMENT '竞赛开始时间',
    end_time datetime NOT NULL COMMENT '竞赛结束时间',
    status tinyint NOT NULL DEFAULT 0 COMMENT '是否发布 0:未发布 1:已发布',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (exam_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '竞赛';


-- 题目与竞赛是多对多：一道题可以出现在多个竞赛中，因此单独建关系表
CREATE TABLE tb_exam_question (
    exam_question_id bigint unsigned NOT NULL COMMENT '竞赛题目关系id（主键）',
    question_id bigint unsigned NOT NULL COMMENT '题目id',
    exam_id bigint unsigned NOT NULL COMMENT '竞赛id',
    question_order int NOT NULL COMMENT '题目顺序',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (exam_question_id),
    KEY idx_exam_id (exam_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '竞赛-题目关系';


-- 用户管理（C端）
-- B端：列表、修改用户状态
-- C端：登录、注册、退出登录、个人中心

CREATE TABLE tb_user (
    user_id bigint unsigned NOT NULL COMMENT '用户id（主键）',
    nick_name varchar(20) COMMENT '用户昵称',
    head_image varchar(100) COMMENT '用户头像',
    sex tinyint COMMENT '性别 1:男 2:女',
    phone char(11) NOT NULL COMMENT '手机号',
    code char(6) COMMENT '验证码',
    email varchar(20) COMMENT '邮箱',
    wechat varchar(20) COMMENT '微信号',
    school_name varchar(20) COMMENT '学校',
    major_name varchar(20) COMMENT '专业',
    introduce varchar(100) COMMENT '个人介绍',
    status tinyint NOT NULL COMMENT '用户状态 0:拉黑 1:正常',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY idx_user_phone (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'C端用户';


-- 竞赛报名与赛后成绩：报名时写入，赛后由 XXL-JOB 回填 score / exam_rank
CREATE TABLE tb_user_exam (
    user_exam_id bigint unsigned NOT NULL COMMENT '用户竞赛关系id',
    user_id bigint unsigned NOT NULL COMMENT '用户id',
    exam_id bigint unsigned NOT NULL COMMENT '竞赛id',
    score int unsigned COMMENT '得分',
    exam_rank int unsigned COMMENT '排名',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (user_exam_id),
    UNIQUE KEY idx_user_exam (user_id, exam_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '竞赛报名与成绩';


-- 提交记录：按 (user_id, question_id, exam_id) 覆盖写，只保留最近一次
CREATE TABLE tb_user_submit (
    submit_id bigint unsigned NOT NULL COMMENT '提交记录id',
    user_id bigint unsigned NOT NULL COMMENT '用户id',
    question_id bigint unsigned NOT NULL COMMENT '题目id',
    exam_id bigint unsigned COMMENT '竞赛id，练习提交为 NULL',
    program_type tinyint NOT NULL COMMENT '代码类型 0:Java 1:C++ 2:Go',
    user_code mediumtext NOT NULL COMMENT '用户代码',
    pass tinyint NOT NULL COMMENT '0:未通过 1:通过',
    exe_message varchar(500) NOT NULL COMMENT '执行结果',
    case_judge_res longtext COMMENT '逐用例判题明细（JSON）',
    score int NOT NULL DEFAULT 0 COMMENT '得分',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime(3) NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime(3) COMMENT '更新时间',
    PRIMARY KEY (submit_id),
    exam_scope bigint unsigned GENERATED ALWAYS AS (COALESCE(exam_id, 0)) STORED,
    is_practice tinyint GENERATED ALWAYS AS (exam_id IS NULL) STORED,
    UNIQUE KEY idx_user_question (user_id, question_id, exam_scope, is_practice)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '代码提交';

-- 每次提交的不可变历史；tb_user_submit 继续作为每题最新结果投影。
CREATE TABLE tb_user_submission (
    submit_id bigint unsigned NOT NULL COMMENT '提交id',
    user_id bigint unsigned NOT NULL COMMENT '用户id',
    question_id bigint unsigned NOT NULL COMMENT '题目id',
    exam_id bigint unsigned NULL COMMENT '竞赛id，练习提交为NULL',
    program_type tinyint NOT NULL COMMENT '语言类型',
    user_code mediumtext NOT NULL COMMENT '提交代码',
    status varchar(32) NOT NULL COMMENT 'JUDGING/ACCEPTED/WRONG_ANSWER/COMPILE_ERROR/TIME_LIMIT_EXCEEDED/MEMORY_LIMIT_EXCEEDED/SYSTEM_ERROR',
    pass tinyint NULL COMMENT '0未通过 1通过，判题完成前为NULL',
    score int NOT NULL DEFAULT 0 COMMENT '本次得分',
    exe_message varchar(500) NULL COMMENT '判题摘要',
    case_judge_res longtext NULL COMMENT '逐用例判题结果JSON',
    create_time datetime(3) NOT NULL COMMENT '提交时间',
    judge_finish_time datetime(3) NULL COMMENT '判题完成时间',
    PRIMARY KEY (submit_id),
    KEY idx_submission_user_time (user_id, create_time, submit_id),
    KEY idx_submission_user_question (user_id, question_id, exam_id, create_time),
    KEY idx_submission_exam_user (exam_id, user_id, question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户提交历史';

-- 管理员手工编排的专题学习题单
CREATE TABLE tb_learning_collection (
    collection_id bigint unsigned NOT NULL,
    title varchar(100) NOT NULL,
    description varchar(1000) NULL,
    publish_status tinyint NOT NULL DEFAULT 0 COMMENT '0草稿 1已发布',
    sort_order int NOT NULL DEFAULT 0,
    create_by bigint unsigned NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (collection_id),
    KEY idx_collection_public (publish_status, sort_order, collection_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '专题学习题单';

CREATE TABLE tb_learning_collection_item (
    item_id bigint unsigned NOT NULL,
    collection_id bigint unsigned NOT NULL,
    question_id bigint unsigned NOT NULL,
    sort_order int NOT NULL,
    create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (item_id),
    UNIQUE KEY uk_collection_question (collection_id, question_id),
    UNIQUE KEY uk_collection_order (collection_id, sort_order),
    KEY idx_collection_item_question (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题单题目顺序';

CREATE TABLE tb_user_collection (
    user_id bigint unsigned NOT NULL,
    collection_id bigint unsigned NOT NULL,
    join_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, collection_id),
    KEY idx_user_collection_join (user_id, join_time),
    KEY idx_collection_members (collection_id, join_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户加入题单';

CREATE TABLE tb_user_collection_progress (
    user_id bigint unsigned NOT NULL,
    collection_id bigint unsigned NOT NULL,
    question_id bigint unsigned NOT NULL,
    progress_status tinyint NOT NULL DEFAULT 0 COMMENT '0未开始 1进行中 2已完成',
    completed_time datetime(3) NULL,
    update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, collection_id, question_id),
    KEY idx_user_collection_progress (user_id, collection_id, progress_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题单学习进度';


-- 消息内容表：同一条消息体可投递给多个接收人
CREATE TABLE tb_message_text (
    text_id bigint unsigned NOT NULL COMMENT '消息内容id（主键）',
    message_title varchar(100) NOT NULL COMMENT '消息标题',
    message_content varchar(200) NOT NULL COMMENT '消息内容',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (text_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息内容';


-- 消息投递表：发送人、接收人与消息体的关系
CREATE TABLE tb_message (
    message_id bigint unsigned NOT NULL COMMENT '消息id（主键）',
    text_id bigint unsigned NOT NULL COMMENT '消息内容id',
    send_id bigint unsigned NOT NULL COMMENT '消息发送人id',
    rec_id bigint unsigned NOT NULL COMMENT '消息接收人id',
    read_time datetime(3) NULL COMMENT '阅读时间',
    deleted_time datetime(3) NULL COMMENT '用户删除时间',
    create_by bigint unsigned NOT NULL COMMENT '创建人',
    create_time datetime NOT NULL COMMENT '创建时间',
    update_by bigint unsigned COMMENT '更新人',
    update_time datetime COMMENT '更新时间',
    PRIMARY KEY (message_id),
    KEY idx_rec_id (rec_id),
    KEY idx_rec_unread (rec_id, read_time),
    KEY idx_rec_visible (rec_id, deleted_time, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '消息投递';

-- 竞赛社区，新库与 upgrade-community.sql 共用同一组表定义。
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
