-- V4: SPU -> SKU Template -> Item 三层架构
-- 运行前请确保数据库 mobile_display_assistant 已存在

-- ==================== 1. 标准机型表 (SPU) ====================
CREATE TABLE IF NOT EXISTS `phone_spu` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `brand`      VARCHAR(50)  NOT NULL COMMENT '品牌',
  `model`      VARCHAR(100) NOT NULL COMMENT '型号',
  `status`     TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  `created_at` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_brand_model` (`brand`, `model`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='标准机型表(SPU)';

-- ==================== 2. SKU 模板表 ====================
CREATE TABLE IF NOT EXISTS `phone_sku_template` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `spu_id`       BIGINT       NOT NULL COMMENT '关联SPU ID',
  `color`        VARCHAR(50)  NOT NULL COMMENT '颜色',
  `ram`          VARCHAR(20)  NOT NULL COMMENT '运行内存',
  `rom`          VARCHAR(20)  NOT NULL COMMENT '存储容量',
  `network_type` VARCHAR(20)  NOT NULL COMMENT '网络类型',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  `created_at`   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_spu_spec` (`spu_id`, `color`, `ram`, `rom`, `network_type`),
  KEY `idx_spu_id` (`spu_id`),
  CONSTRAINT `fk_sku_spu` FOREIGN KEY (`spu_id`) REFERENCES `phone_spu` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU规格模板表';

-- ==================== 3. 商家单机货源表 (Item) ====================
CREATE TABLE IF NOT EXISTS `merchant_phone_item` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `sku_id`          BIGINT        NOT NULL COMMENT '关联SKU模板ID',
  `seller_id`       BIGINT        NOT NULL COMMENT '商家(卖家)用户ID',
  `price`           DECIMAL(10,2) NOT NULL COMMENT '售价(元)',
  `original_price`  DECIMAL(10,2) DEFAULT NULL COMMENT '新机参考价(元)',
  `condition_level` TINYINT       NOT NULL COMMENT '成色等级 1=全新 2=充新 3=靓 4=小花 5=大花',
  `condition_desc`  VARCHAR(200)  DEFAULT NULL COMMENT '成色补充描述',
  `battery_health`  INT           DEFAULT NULL COMMENT '电池健康度(0-100)',
  `repair_history`  VARCHAR(200)  DEFAULT NULL COMMENT '维修历史',
  `screen_condition` VARCHAR(100) DEFAULT NULL COMMENT '屏幕状况',
  `body_condition`  VARCHAR(100)  DEFAULT NULL COMMENT '机身状况',
  `images`          JSON          NOT NULL COMMENT '实拍图片URL数组',
  `accessories`     VARCHAR(200)  DEFAULT NULL COMMENT '配件清单',
  `contact_phone`   VARCHAR(20)   DEFAULT '' COMMENT '联系电话',
  `contact_wechat`  VARCHAR(50)   DEFAULT NULL COMMENT '微信号',
  `description`     VARCHAR(500)  DEFAULT NULL COMMENT '商品描述',
  `warranty_status` VARCHAR(100)  DEFAULT NULL COMMENT '保修状态',
  `tags`            JSON          DEFAULT NULL COMMENT '标签数组',
  `views`           INT           NOT NULL DEFAULT 0 COMMENT '浏览量',
  `collections`     INT           NOT NULL DEFAULT 0 COMMENT '收藏量',
  `status`          TINYINT       NOT NULL DEFAULT 4 COMMENT '1=已上架 2=已下架 3=已售出 4=待审核 5=已拒绝',
  `reject_reason`   VARCHAR(200)  DEFAULT NULL COMMENT '拒绝原因',
  `submit_count`    INT           NOT NULL DEFAULT 1 COMMENT '提交审核次数',
  `is_deleted`      TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除 0=正常 1=已删除',
  `created_at`      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_seller_id` (`seller_id`),
  KEY `idx_sku_id` (`sku_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_item_sku` FOREIGN KEY (`sku_id`) REFERENCES `phone_sku_template` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家单机货源表(Item)';

-- ==================== 4. 种子数据：SPU ====================
INSERT INTO `phone_spu` (`brand`, `model`, `status`) VALUES
('Apple',    'iPhone 15 Pro Max',   1),
('Apple',    'iPhone 15 Pro',       1),
('Apple',    'iPhone 15',           1),
('Apple',    'iPhone 14 Pro Max',   1),
('Apple',    'iPhone 14',           1),
('华为',     'Mate 60 Pro',         1),
('华为',     'Mate 60',             1),
('华为',     'Pura 70 Pro',         1),
('小米',     '14 Pro',              1),
('小米',     '14',                  1),
('OPPO',     'Find X7 Ultra',       1),
('vivo',     'X100 Pro',            1),
('三星',     'Galaxy S24 Ultra',    1),
('荣耀',     'Magic6 Pro',          1),
('一加',     '12',                  1);

-- ==================== 5. 种子数据：SKU 模板 ====================
-- iPhone 15 Pro Max
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(1, '原色钛金属', '8GB', '256GB', '5G', 1),
(1, '原色钛金属', '8GB', '512GB', '5G', 1),
(1, '蓝色钛金属', '8GB', '256GB', '5G', 1),
(1, '白色钛金属', '8GB', '256GB', '5G', 1),
(1, '黑色钛金属', '8GB', '256GB', '5G', 1),
(1, '黑色钛金属', '8GB', '512GB', '5G', 1),
(1, '黑色钛金属', '8GB', '1TB',   '5G', 1);

-- iPhone 15 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(2, '原色钛金属', '8GB', '128GB', '5G', 1),
(2, '原色钛金属', '8GB', '256GB', '5G', 1),
(2, '蓝色钛金属', '8GB', '256GB', '5G', 1),
(2, '白色钛金属', '8GB', '256GB', '5G', 1),
(2, '黑色钛金属', '8GB', '256GB', '5G', 1);

-- iPhone 15
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(3, '粉色',  '6GB', '128GB', '5G', 1),
(3, '黄色',  '6GB', '128GB', '5G', 1),
(3, '绿色',  '6GB', '128GB', '5G', 1),
(3, '蓝色',  '6GB', '128GB', '5G', 1),
(3, '黑色',  '6GB', '128GB', '5G', 1),
(3, '粉色',  '6GB', '256GB', '5G', 1),
(3, '黑色',  '6GB', '256GB', '5G', 1);

-- iPhone 14 Pro Max
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(4, '深空黑', '6GB', '128GB', '5G', 1),
(4, '深空黑', '6GB', '256GB', '5G', 1),
(4, '银色',   '6GB', '256GB', '5G', 1),
(4, '暗紫色', '6GB', '256GB', '5G', 1),
(4, '金色',   '6GB', '256GB', '5G', 1);

-- iPhone 14
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(5, '午夜色', '6GB', '128GB', '5G', 1),
(5, '星光色', '6GB', '128GB', '5G', 1),
(5, '蓝色',   '6GB', '128GB', '5G', 1),
(5, '紫色',   '6GB', '128GB', '5G', 1),
(5, '红色',   '6GB', '128GB', '5G', 1),
(5, '午夜色', '6GB', '256GB', '5G', 1);

-- 华为 Mate 60 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(6, '雅川青', '12GB', '256GB', '5G', 1),
(6, '雅川青', '12GB', '512GB', '5G', 1),
(6, '白沙银', '12GB', '256GB', '5G', 1),
(6, '南糯紫', '12GB', '256GB', '5G', 1),
(6, '雅丹黑', '12GB', '256GB', '5G', 1);

-- 华为 Mate 60
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(7, '雅川青', '12GB', '256GB', '5G', 1),
(7, '白沙银', '12GB', '256GB', '5G', 1),
(7, '雅丹黑', '12GB', '256GB', '5G', 1);

-- 华为 Pura 70 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(8, '雪域白', '12GB', '256GB', '5G', 1),
(8, '羽砂黑', '12GB', '256GB', '5G', 1),
(8, '风信紫', '12GB', '512GB', '5G', 1);

-- 小米 14 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(9, '黑色', '12GB', '256GB', '5G', 1),
(9, '白色', '12GB', '256GB', '5G', 1),
(9, '岩石青', '12GB', '256GB', '5G', 1),
(9, '黑色', '16GB', '512GB', '5G', 1);

-- 小米 14
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(10, '黑色', '12GB', '256GB', '5G', 1),
(10, '白色', '12GB', '256GB', '5G', 1),
(10, '岩石青', '12GB', '256GB', '5G', 1);

-- OPPO Find X7 Ultra
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(11, '海阔天空', '16GB', '256GB', '5G', 1),
(11, '大漠银月', '16GB', '256GB', '5G', 1),
(11, '松影墨韵', '16GB', '512GB', '5G', 1);

-- vivo X100 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(12, '落日橙', '12GB', '256GB', '5G', 1),
(12, '星迹蓝', '12GB', '256GB', '5G', 1),
(12, '辰夜黑', '16GB', '512GB', '5G', 1);

-- 三星 Galaxy S24 Ultra
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(13, '钛灰色', '12GB', '256GB', '5G', 1),
(13, '钛黑色', '12GB', '256GB', '5G', 1),
(13, '钛暮紫', '12GB', '512GB', '5G', 1),
(13, '钛川蓝', '12GB', '512GB', '5G', 1);

-- 荣耀 Magic6 Pro
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(14, '祁连雪', '12GB', '256GB', '5G', 1),
(14, '海湖青', '12GB', '256GB', '5G', 1),
(14, '绒黑色', '12GB', '512GB', '5G', 1);

-- 一加 12
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`) VALUES
(15, '留白', '12GB', '256GB', '5G', 1),
(15, '岩黑', '12GB', '256GB', '5G', 1),
(15, '苍绿', '16GB', '512GB', '5G', 1);
