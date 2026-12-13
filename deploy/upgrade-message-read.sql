-- 备份数据库后执行一次，为站内消息增加逐条已读状态。
ALTER TABLE tb_message
    ADD COLUMN read_time datetime(3) NULL COMMENT '阅读时间' AFTER rec_id,
    ADD KEY idx_rec_unread (rec_id, read_time);
