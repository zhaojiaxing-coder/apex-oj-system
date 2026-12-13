-- 先备份数据库，建议在暂停提交写入后执行。
-- 回填只能恢复 tb_user_submit 当前保留的最新记录，已被旧覆盖写抹去的尝试无法恢复。
CREATE TABLE tb_user_submission (
    submit_id bigint unsigned NOT NULL COMMENT '提交id',
    user_id bigint unsigned NOT NULL COMMENT '用户id',
    question_id bigint unsigned NOT NULL COMMENT '题目id',
    exam_id bigint unsigned NULL COMMENT '竞赛id，练习提交为NULL',
    program_type tinyint NOT NULL COMMENT '语言类型',
    user_code mediumtext NOT NULL COMMENT '提交代码',
    status varchar(32) NOT NULL COMMENT '判题状态',
    pass tinyint NULL COMMENT '0未通过 1通过',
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

INSERT INTO tb_user_submission
    (submit_id, user_id, question_id, exam_id, program_type, user_code, status, pass, score,
     exe_message, case_judge_res, create_time, judge_finish_time)
SELECT submit_id, user_id, question_id, exam_id, program_type, user_code,
       CASE WHEN pass = 1 THEN 'ACCEPTED' ELSE 'WRONG_ANSWER' END,
       pass, score, exe_message, case_judge_res, create_time, COALESCE(update_time, create_time)
FROM tb_user_submit;
