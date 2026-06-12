-- V17: Multi-login identity table.
-- users.id remains the only business user id. Phone, WeChat openid and unionid are login credentials.

CREATE TABLE IF NOT EXISTS `user_login_identities` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `user_id` BIGINT NOT NULL COMMENT 'users.id',
    `identity_type` VARCHAR(32) NOT NULL COMMENT 'phone / wechat_openid / wechat_unionid',
    `appid` VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'Mini program appid, empty for global credentials like phone',
    `identifier` VARCHAR(191) NOT NULL COMMENT 'Credential identifier',
    `verified` TINYINT NOT NULL DEFAULT 1 COMMENT '0=unverified 1=verified',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '0=disabled 1=active',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `last_login_at` DATETIME DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_login_identity` (`identity_type`, `appid`, `identifier`),
    KEY `idx_login_identity_user` (`user_id`),
    CONSTRAINT `fk_login_identity_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='User login credentials bound to users.id';

INSERT IGNORE INTO `user_login_identities` (`user_id`, `identity_type`, `appid`, `identifier`, `verified`, `status`, `created_at`, `updated_at`)
SELECT `id`, 'phone', '', `phone`, 1, 1, COALESCE(`created_at`, NOW()), COALESCE(`updated_at`, NOW())
FROM `users`
WHERE `phone` IS NOT NULL AND `phone` <> '';

INSERT IGNORE INTO `user_login_identities` (`user_id`, `identity_type`, `appid`, `identifier`, `verified`, `status`, `created_at`, `updated_at`)
SELECT `id`, 'wechat_openid', '', `openid`, 1, 1, COALESCE(`created_at`, NOW()), COALESCE(`updated_at`, NOW())
FROM `users`
WHERE `openid` IS NOT NULL
  AND `openid` <> ''
  AND `openid` NOT LIKE 'phone\_%'
  AND `openid` NOT LIKE 'wx\_%';

INSERT IGNORE INTO `user_login_identities` (`user_id`, `identity_type`, `appid`, `identifier`, `verified`, `status`, `created_at`, `updated_at`)
SELECT `id`, 'wechat_unionid', '', `unionid`, 1, 1, COALESCE(`created_at`, NOW()), COALESCE(`updated_at`, NOW())
FROM `users`
WHERE `unionid` IS NOT NULL AND `unionid` <> '';
