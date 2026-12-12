-- 在目标库中执行一次。先暂停写入并备份。下列查询如有结果，需先核对重复记录。
-- 整条 ALTER 由 InnoDB 原子执行，重复键会使其失败，脚本不会删除历史数据。
SELECT user_id, question_id, exam_id, COUNT(*) AS duplicates
FROM tb_user_submit GROUP BY user_id, question_id, exam_id HAVING COUNT(*) > 1;

ALTER TABLE tb_user_submit
    MODIFY user_code mediumtext NOT NULL COMMENT '用户代码',
    MODIFY case_judge_res longtext COMMENT '逐用例判题明细（JSON）',
    MODIFY create_time datetime(3) NOT NULL COMMENT '创建时间',
    MODIFY update_time datetime(3) COMMENT '更新时间',
    ADD exam_scope bigint unsigned GENERATED ALWAYS AS (COALESCE(exam_id, 0)) STORED,
    ADD is_practice tinyint GENERATED ALWAYS AS (exam_id IS NULL) STORED,
    DROP INDEX idx_user_question,
    ADD UNIQUE KEY idx_user_question (user_id, question_id, exam_scope, is_practice);
