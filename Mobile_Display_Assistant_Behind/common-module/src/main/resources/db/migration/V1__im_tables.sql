-- IM聊天消息表
CREATE TABLE IF NOT EXISTS `im_chat_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `conversation_id` BIGINT NOT NULL COMMENT '会话ID',
  `sender_id` BIGINT NOT NULL COMMENT '发送者ID',
  `sender_type` TINYINT NOT NULL COMMENT '发送者类型：1-用户，2-商家',
  `receiver_id` BIGINT NOT NULL COMMENT '接收者ID',
  `receiver_type` TINYINT NOT NULL COMMENT '接收者类型：1-用户，2-商家',
  `msg_type` TINYINT NOT NULL COMMENT '消息类型：1-文本，2-图片，3-语音，4-视频',
  `content` TEXT COMMENT '消息内容',
  `msg_key` VARCHAR(128) NOT NULL COMMENT '腾讯云消息唯一标识',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_msg_key` (`msg_key`),
  INDEX `idx_conversation_created` (`conversation_id`, `created_at`),
  INDEX `idx_sender_created` (`sender_id`, `created_at`),
  INDEX `idx_receiver_created` (`receiver_id`, `created_at`),
  INDEX `idx_sender_receiver` (`sender_id`, `receiver_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='IM聊天消息表';

-- IM违禁词表
CREATE TABLE IF NOT EXISTS `im_sensitive_word` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `word` VARCHAR(100) NOT NULL COMMENT '违禁词',
  `level` TINYINT NOT NULL DEFAULT 1 COMMENT '敏感级别：1-警告，2-替换，3-拦截',
  `replacement` VARCHAR(100) DEFAULT '***' COMMENT '替换词',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_word` (`word`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='IM违禁词表';

-- IM会话表
CREATE TABLE IF NOT EXISTS `im_conversation` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '会话ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `merchant_id` BIGINT NOT NULL COMMENT '商家ID',
  `last_msg_content` TEXT COMMENT '最后一条消息内容',
  `last_msg_time` DATETIME COMMENT '最后消息时间',
  `last_msg_type` TINYINT COMMENT '最后消息类型',
  `user_unread_count` INT NOT NULL DEFAULT 0 COMMENT '用户未读消息数',
  `merchant_unread_count` INT NOT NULL DEFAULT 0 COMMENT '商家未读消息数',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '会话状态：1-正常，0-关闭',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_merchant` (`user_id`, `merchant_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_merchant_id` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='IM会话表';

-- 初始化违禁词示例数据
INSERT INTO `im_sensitive_word` (`word`, `level`, `replacement`) VALUES
('违禁', 2, '***'),
('敏感', 2, '***'),
('垃圾', 2, '***');
