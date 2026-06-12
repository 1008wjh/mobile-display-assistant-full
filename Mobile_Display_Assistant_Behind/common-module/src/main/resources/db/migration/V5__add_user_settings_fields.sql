-- V5: users 表新增商家设置字段 + 逻辑删除字段
ALTER TABLE `users`
    ADD COLUMN `default_contact_phone`  VARCHAR(20)  NULL DEFAULT NULL COMMENT '默认联系电话' AFTER `password`,
    ADD COLUMN `default_contact_wechat` VARCHAR(50)  NULL DEFAULT NULL COMMENT '默认联系微信' AFTER `default_contact_phone`,
    ADD COLUMN `is_watermark_enabled`   TINYINT      NOT NULL DEFAULT 0 COMMENT '实拍图自动加水印 0=关闭 1=开启' AFTER `default_contact_wechat`,
    ADD COLUMN `is_notification_enabled` TINYINT     NOT NULL DEFAULT 1 COMMENT '新消息通知 0=关闭 1=开启' AFTER `is_watermark_enabled`,
    ADD COLUMN `is_deleted`             TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 0=正常 1=已删除' AFTER `is_notification_enabled`;
