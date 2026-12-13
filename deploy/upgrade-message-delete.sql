-- 备份数据库后执行一次，为用户消息收件箱增加可恢复的软删除状态。
ALTER TABLE tb_message
    ADD COLUMN deleted_time datetime(3) NULL COMMENT '用户删除时间' AFTER read_time,
    ADD KEY idx_rec_visible (rec_id, deleted_time, create_time);
