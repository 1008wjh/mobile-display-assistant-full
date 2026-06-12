-- V9: "去 phone 化"重构 — 创建通用 product_spu / merchant_offer 表，迁移旧数据
-- 注意：本脚本采用"新建+迁移+重命名旧表"策略，确保数据完整性

-- ============================================================
-- 1. 创建通用 SPU 表 (替代 phone_spu)
-- ============================================================
CREATE TABLE IF NOT EXISTS `product_spu` (
    `id`                 BIGINT        NOT NULL AUTO_INCREMENT,
    `category_id`        BIGINT        NOT NULL DEFAULT 1  COMMENT '关联category.id',
    `brand`              VARCHAR(50)   NOT NULL             COMMENT '品牌',
    `model`              VARCHAR(100)  NOT NULL             COMMENT '型号',
    `official_price`     DECIMAL(10,2) DEFAULT NULL         COMMENT '官方指导价(划线价)',
    `dynamic_attributes` JSON          DEFAULT NULL         COMMENT '品类特有基础参数(JSON)，如电脑的CPU/显卡',
    `status`             TINYINT       DEFAULT 1            COMMENT '1=启用 0=停用',
    `created_at`         TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    `updated_at`         TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_brand_model` (`brand`, `model`),
    KEY `idx_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用标准品(SPU)表';

-- ============================================================
-- 2. 创建通用商家货源表 (替代 merchant_phone_item + phone_sku_template)
-- ============================================================
CREATE TABLE IF NOT EXISTS `merchant_offer` (
    `id`                 BIGINT        NOT NULL AUTO_INCREMENT,
    `spu_id`             BIGINT        NOT NULL             COMMENT '关联product_spu.id',
    `seller_id`          BIGINT        NOT NULL             COMMENT '商家用户ID',

    -- SKU 规格 (原 phone_sku_template 的维度，现以内嵌方式存储)
    `sku_specs`          JSON          DEFAULT NULL         COMMENT 'SKU规格维度(JSON)，如{"color":"黑色","ram":"8GB"}',

    -- 价格与库存
    `price`              DECIMAL(10,2) NOT NULL             COMMENT '商家实际售价',
    `original_price`     DECIMAL(10,2) DEFAULT NULL         COMMENT '新机/原价参考',
    `stock`              INT           DEFAULT 1            COMMENT '库存数量',

    -- 成色与状况
    `condition_level`    TINYINT       NOT NULL             COMMENT '成色等级：1=全新 2=充新 3=靓 4=小花 5=大花',
    `condition_desc`     VARCHAR(200)  DEFAULT NULL         COMMENT '成色补充描述',
    `dynamic_attributes` JSON          DEFAULT NULL         COMMENT '品类特有商品属性(JSON)',

    -- 商品内容
    `description`        VARCHAR(500)  DEFAULT NULL         COMMENT '商品描述',
    `images`             JSON          DEFAULT NULL         COMMENT '实拍图片URL数组',
    `tags`               JSON          DEFAULT NULL         COMMENT '标签数组',

    -- 联系方式
    `contact_phone`      VARCHAR(20)   DEFAULT ''           COMMENT '联系电话',
    `contact_wechat`     VARCHAR(50)   DEFAULT NULL         COMMENT '微信号',

    -- 流量与状态
    `views`              INT           DEFAULT 0            COMMENT '浏览次数',
    `collections`        INT           DEFAULT 0            COMMENT '收藏次数',
    `publish_time`       TIMESTAMP     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    `status`             TINYINT       DEFAULT 4            COMMENT '1=上架 2=下架 3=已售 4=待审核 5=驳回 6=管理员下架',
    `reject_reason`      VARCHAR(255)  DEFAULT NULL         COMMENT '驳回原因',
    `reviewed_by`        BIGINT        DEFAULT NULL         COMMENT '审核管理员ID',
    `reviewed_at`        TIMESTAMP     NULL                 COMMENT '审核时间',
    `submit_count`       INT           DEFAULT 1            COMMENT '提交审核次数',

    -- 通用字段
    `is_deleted`         TINYINT       DEFAULT 0            COMMENT '逻辑删除',
    `created_at`         TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    `updated_at`         TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (`id`),
    KEY `idx_spu` (`spu_id`),
    KEY `idx_seller` (`seller_id`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_offer_spu` FOREIGN KEY (`spu_id`) REFERENCES `product_spu` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通用商家货源(Offer)表';

-- ============================================================
-- 3. 数据迁移：phone_spu → product_spu
-- ============================================================
INSERT INTO `product_spu` (`id`, `category_id`, `brand`, `model`, `status`, `created_at`, `updated_at`)
SELECT `id`, `category_id`, `brand`, `model`, `status`, `created_at`, `updated_at`
FROM `phone_spu`;

-- ============================================================
-- 4. 数据迁移：merchant_phone_item + phone_sku_template → merchant_offer
--    通过 sku_id 关联 phone_sku_template，将 SKU 规格扁平化为 JSON
-- ============================================================
INSERT INTO `merchant_offer` (
    `id`, `spu_id`, `seller_id`, `sku_specs`,
    `price`, `original_price`, `stock`,
    `condition_level`, `condition_desc`, `dynamic_attributes`,
    `description`, `images`, `tags`,
    `contact_phone`, `contact_wechat`,
    `views`, `collections`, `publish_time`,
    `status`, `reject_reason`, `reviewed_by`, `reviewed_at`, `submit_count`,
    `is_deleted`, `created_at`, `updated_at`
)
SELECT
    i.`id`,
    k.`spu_id`,
    i.`seller_id`,
    -- 将 SKU 四元组组装为 JSON
    JSON_OBJECT(
        'color', IFNULL(k.`color`, ''),
        'ram',   IFNULL(k.`ram`, ''),
        'rom',   IFNULL(k.`rom`, ''),
        'network_type', IFNULL(k.`network_type`, '')
    ),
    i.`price`,
    i.`original_price`,
    1,
    i.`condition_level`,
    i.`condition_desc`,
    i.`dynamic_attributes`,
    i.`description`,
    i.`images`,
    i.`tags`,
    IFNULL(i.`contact_phone`, ''),
    i.`contact_wechat`,
    i.`views`,
    i.`collections`,
    i.`created_at`,
    i.`status`,
    i.`reject_reason`,
    i.`reviewed_by`,
    i.`reviewed_at`,
    i.`submit_count`,
    i.`is_deleted`,
    i.`created_at`,
    i.`updated_at`
FROM `merchant_phone_item` i
INNER JOIN `phone_sku_template` k ON k.`id` = i.`sku_id`;

-- ============================================================
-- 5. 重命名旧表（保留备份，不删除）
-- ============================================================
RENAME TABLE `phone_spu`           TO `_bak_phone_spu`;
RENAME TABLE `phone_sku_template`  TO `_bak_phone_sku_template`;
RENAME TABLE `merchant_phone_item` TO `_bak_merchant_phone_item`;
