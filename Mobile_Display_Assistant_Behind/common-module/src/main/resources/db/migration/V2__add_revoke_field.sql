-- 添加消息撤回字段
ALTER TABLE chat_messages ADD COLUMN revoked TINYINT(1) DEFAULT 0 COMMENT '是否已撤回';

-- 添加索引优化查询
CREATE INDEX idx_conversation_revoked ON chat_messages(conversation_id, revoked);
