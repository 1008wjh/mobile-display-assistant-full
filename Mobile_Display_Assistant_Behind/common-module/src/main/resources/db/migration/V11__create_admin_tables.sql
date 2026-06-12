-- V11: 管理端模块所需的表

-- 管理员表
CREATE TABLE IF NOT EXISTS `admins` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT,
    `username`        VARCHAR(50)  NOT NULL,
    `password_hash`   VARCHAR(255) NOT NULL COMMENT 'BCrypt hash',
    `nickname`        VARCHAR(50)  NOT NULL,
    `role`            VARCHAR(20)  NOT NULL DEFAULT 'admin' COMMENT 'admin / super_admin',
    `status`          TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=禁用',
    `login_fail_count` INT         NOT NULL DEFAULT 0,
    `locked_until`    DATETIME     DEFAULT NULL,
    `created_at`      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- 默认超级管理员（密码: admin123456）
INSERT INTO `admins` (`username`, `password_hash`, `nickname`, `role`) VALUES
('admin', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', '超级管理员', 'super_admin');

-- 审核操作日志表
CREATE TABLE IF NOT EXISTS `audit_logs` (
    `id`            BIGINT      NOT NULL AUTO_INCREMENT,
    `operator_id`   BIGINT      NOT NULL,
    `operator_role` VARCHAR(20) NOT NULL,
    `action`        VARCHAR(50) NOT NULL,
    `target_type`   VARCHAR(30) DEFAULT NULL,
    `target_id`     BIGINT      DEFAULT NULL,
    `detail`        VARCHAR(500) DEFAULT NULL,
    `ip_address`    VARCHAR(50) DEFAULT NULL,
    `created_at`    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_operator` (`operator_id`),
    KEY `idx_target` (`target_type`, `target_id`),
    KEY `idx_created` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审核操作日志表';

-- 通知日志表
CREATE TABLE IF NOT EXISTS `notification_logs` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `event_type`    VARCHAR(50)  NOT NULL,
    `receiver_type` VARCHAR(20)  NOT NULL COMMENT 'user / merchant / admin',
    `receiver_id`   BIGINT       NOT NULL,
    `title`         VARCHAR(100) NOT NULL,
    `content`       TEXT,
    `channel`       VARCHAR(20)  NOT NULL DEFAULT 'in_app' COMMENT 'in_app / sms',
    `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
    `created_at`    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_receiver` (`receiver_type`, `receiver_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知日志表';

-- 处罚记录表
CREATE TABLE IF NOT EXISTS `punishment_records` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT,
    `target_type`      VARCHAR(30)  NOT NULL COMMENT 'user / merchant / merchant_phone / conversation',
    `target_id`        BIGINT       NOT NULL,
    `punishment_level` TINYINT      NOT NULL COMMENT '1=警告 2=封禁 3=永久封禁',
    `reason`           VARCHAR(500) NOT NULL,
    `operator_id`      BIGINT       NOT NULL,
    `related_phone_id` BIGINT       DEFAULT NULL,
    `created_at`       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='处罚记录表';

-- 系统配置表
CREATE TABLE IF NOT EXISTS `system_configs` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT,
    `config_key`   VARCHAR(100) NOT NULL,
    `config_value` TEXT         NOT NULL,
    `description`  VARCHAR(255) DEFAULT NULL,
    `updated_at`   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';
