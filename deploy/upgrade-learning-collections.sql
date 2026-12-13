-- 备份数据库后执行一次，创建手工题单与个人学习进度表。
CREATE TABLE tb_learning_collection (
 collection_id bigint unsigned NOT NULL, title varchar(100) NOT NULL, description varchar(1000) NULL,
 publish_status tinyint NOT NULL DEFAULT 0 COMMENT '0草稿 1已发布', sort_order int NOT NULL DEFAULT 0,
 create_by bigint unsigned NOT NULL, create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 PRIMARY KEY(collection_id), KEY idx_collection_public(publish_status,sort_order,collection_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='专题学习题单';
CREATE TABLE tb_learning_collection_item (
 item_id bigint unsigned NOT NULL, collection_id bigint unsigned NOT NULL, question_id bigint unsigned NOT NULL,
 sort_order int NOT NULL, create_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), PRIMARY KEY(item_id),
 UNIQUE KEY uk_collection_question(collection_id,question_id), UNIQUE KEY uk_collection_order(collection_id,sort_order), KEY idx_collection_item_question(question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题单题目顺序';
CREATE TABLE tb_user_collection (
 user_id bigint unsigned NOT NULL, collection_id bigint unsigned NOT NULL, join_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 PRIMARY KEY(user_id,collection_id), KEY idx_user_collection_join(user_id,join_time), KEY idx_collection_members(collection_id,join_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户加入题单';
CREATE TABLE tb_user_collection_progress (
 user_id bigint unsigned NOT NULL, collection_id bigint unsigned NOT NULL, question_id bigint unsigned NOT NULL,
 progress_status tinyint NOT NULL DEFAULT 0 COMMENT '0未开始 1进行中 2已完成', completed_time datetime(3) NULL,
 update_time datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
 PRIMARY KEY(user_id,collection_id,question_id), KEY idx_user_collection_progress(user_id,collection_id,progress_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题单学习进度';
