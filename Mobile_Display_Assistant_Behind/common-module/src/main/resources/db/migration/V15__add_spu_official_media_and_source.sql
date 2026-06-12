-- 为标准机型补充官方/标准图片与来源认证状态。
ALTER TABLE product_spu
  ADD COLUMN official_images JSON NULL COMMENT '官方/标准展示图URL数组' AFTER official_price,
  ADD COLUMN source VARCHAR(20) NOT NULL DEFAULT 'platform' COMMENT 'platform=平台维护 merchant=商家提交' AFTER status,
  ADD COLUMN verification_status TINYINT NOT NULL DEFAULT 1 COMMENT '0=待认证 1=已认证 2=驳回' AFTER source;

UPDATE product_spu
SET source = 'platform',
    verification_status = 1
WHERE source IS NULL OR source = '';
