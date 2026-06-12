-- V18: Add operation recheck state to admin audit logs.
ALTER TABLE `audit_logs`
    ADD COLUMN `recheck_status` TINYINT NOT NULL DEFAULT 0 COMMENT '0=pending 1=rolled_back 2=modified' AFTER `created_at`,
    ADD COLUMN `recheck_remark` VARCHAR(500) NULL DEFAULT NULL COMMENT 'Recheck remark' AFTER `recheck_status`,
    ADD COLUMN `rechecked_by` BIGINT NULL DEFAULT NULL COMMENT 'Admin ID that performed recheck' AFTER `recheck_remark`,
    ADD COLUMN `rechecked_at` DATETIME NULL DEFAULT NULL COMMENT 'Recheck time' AFTER `rechecked_by`,
    ADD INDEX `idx_recheck_status` (`recheck_status`);
