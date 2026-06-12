-- V8: 多品类动态属性架构
-- 新建商品类目表和类目属性配置表，为现有表新增动态属性JSON列

-- ============================================================
-- 1. 商品类目表
-- ============================================================
CREATE TABLE IF NOT EXISTS `category` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `name`        VARCHAR(50)  NOT NULL COMMENT '类目名称',
    `icon`        VARCHAR(200) DEFAULT NULL COMMENT '类目图标URL',
    `sort_order`  INT          DEFAULT 0  COMMENT '排序权重',
    `status`      TINYINT      DEFAULT 1  COMMENT '1=启用 0=停用',
    `created_at`  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品类目表';

-- ============================================================
-- 2. 类目属性配置表（定义每个类目有哪些动态属性）
-- ============================================================
CREATE TABLE IF NOT EXISTS `category_attribute` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `category_id` BIGINT       NOT NULL COMMENT '关联category.id',
    `attr_key`    VARCHAR(50)  NOT NULL COMMENT '属性标识(英文)',
    `attr_name`   VARCHAR(50)  NOT NULL COMMENT '属性显示名称',
    `input_type`  VARCHAR(20)  NOT NULL COMMENT '输入类型: text/number/picker',
    `options`     JSON         DEFAULT NULL COMMENT 'picker类型可选值数组',
    `is_sku_attr` TINYINT      DEFAULT 0  COMMENT '1=SKU维度属性 0=Item补充属性',
    `is_required` TINYINT      DEFAULT 0  COMMENT '是否必填',
    `sort_order`  INT          DEFAULT 0  COMMENT '表单渲染排序',
    `unit`        VARCHAR(20)  DEFAULT NULL COMMENT '单位后缀(如%)',
    `placeholder` VARCHAR(100) DEFAULT NULL COMMENT '输入提示',
    `created_at`  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_category_attr` (`category_id`, `attr_key`),
    CONSTRAINT `fk_catattr_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='类目属性配置表';

-- ============================================================
-- 3. 修改现有表：新增列
-- ============================================================

-- phone_spu 新增 category_id（默认值1=手机，向后兼容）
ALTER TABLE `phone_spu`
    ADD COLUMN `category_id` BIGINT DEFAULT 1 COMMENT '关联category.id' AFTER `model`;

-- phone_sku_template 新增 JSON 列（非手机品类的SKU规格存储）
ALTER TABLE `phone_sku_template`
    ADD COLUMN `sku_specs` JSON DEFAULT NULL COMMENT '品类特有SKU规格(JSON)' AFTER `network_type`;

-- merchant_phone_item 新增 JSON 列（非手机品类的商品属性存储）
ALTER TABLE `merchant_phone_item`
    ADD COLUMN `dynamic_attributes` JSON DEFAULT NULL COMMENT '品类特有属性(JSON)' AFTER `warranty_status`;

-- ============================================================
-- 4. 插入类目测试数据
-- ============================================================
INSERT INTO `category` (`id`, `name`, `icon`, `sort_order`, `status`) VALUES
(1, '手机',      NULL, 10, 1),
(2, '平板',      NULL, 20, 1),
(3, '笔记本电脑', NULL, 30, 1),
(4, '相机',      NULL, 40, 1),
(5, '智能手表',   NULL, 50, 1),
(6, '其他',      NULL, 99, 1);

-- ============================================================
-- 5. 插入类目属性配置（手机类目 — 复用现有硬编码字段的映射）
-- ============================================================

-- 手机类目 SKU 维度属性（与现有 SKU 表的四列对应）
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(1, 'color',         '外壳颜色',   'picker', '["星光色","深空黑","原色钛金属","蓝色","绿色","粉色","紫色","白色","红色","曜金黑","雅川青","雅丹黑"]', 1, 1, 10,  '请选择颜色'),
(1, 'ram',           '运行内存',   'picker', '["4GB","6GB","8GB","12GB","16GB"]',                                                                                             1, 1, 20,  '请选择内存'),
(1, 'rom',           '存储容量',   'picker', '["64GB","128GB","256GB","512GB","1TB"]',                                                                                          1, 1, 30,  '请选择容量'),
(1, 'network_type',  '网络类型',   'picker', '["5G","4G","全网通","移动联通版","移动版","联通版","电信版","海外版"]',                                                                   1, 1, 40,  '请选择网络');

-- 手机类目 Item 补充属性（与现有 Item 表的硬编码列对应）
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `unit`, `placeholder`) VALUES
(1, 'battery_health',    '电池健康度', 'number',  NULL,                                                                                     0, 0, 50,  '%', '0-100'),
(1, 'screen_condition',  '屏幕状况',   'picker', '["无划痕","轻微划痕","明显划痕","碎裂/缺角"]',                                                        0, 0, 60,  NULL, '请选择'),
(1, 'body_condition',    '机身状况',   'picker', '["无磕碰","轻微磕碰","明显磕碰","严重磨损"]',                                                        0, 0, 70,  NULL, '请选择'),
(1, 'warranty_status',   '保修状态',   'picker', '["在保","已过保","AppleCare+","官方延保","第三方保修"]',                                               0, 0, 80,  NULL, '请选择'),
(1, 'repair_history',    '维修历史',   'text',   NULL,                                                                                     0, 0, 90,  NULL, '无拆修/换过屏幕等');

-- ============================================================
-- 6. 插入相机类目属性配置（演示非手机品类）
-- ============================================================
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `unit`, `placeholder`) VALUES
(4, 'color',          '机身颜色',   'picker', '["黑色","银色","白色","红色"]',                          1, 1, 10,  NULL, '请选择颜色'),
(4, 'lens_type',      '镜头规格',   'text',   NULL,                                                 1, 1, 20,  NULL, '如 EF 24-70mm f/2.8'),
(4, 'shutter_count',  '快门次数',   'number', NULL,                                                 0, 0, 30,  '次', '估算快门使用次数'),
(4, 'sensor_size',    '传感器尺寸', 'picker', '["全画幅","APS-C","M4/3","1英寸"]',                     0, 1, 40,  NULL, '请选择'),
(4, 'body_condition', '机身状况',   'picker', '["无磕碰","轻微磕碰","明显磕碰","严重磨损"]',               0, 0, 50,  NULL, '请选择'),
(4, 'warranty_status','保修状态',   'picker', '["在保","已过保","无保修"]',                             0, 0, 60,  NULL, '请选择');

-- ============================================================
-- 其他类目属性配置（通用属性）
-- ============================================================
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `unit`, `placeholder`) VALUES
(6, 'color',          '颜色/外观',  'text',   NULL,                                                  1, 0, 10,  NULL, '如黑色、银色'),
(6, 'body_condition', '机身状况',   'picker', '["无磕碰","轻微磕碰","明显磕碰","严重磨损"]',                0, 0, 20,  NULL, '请选择'),
(6, 'warranty_status','保修状态',   'picker', '["在保","已过保","无保修"]',                              0, 0, 30,  NULL, '请选择'),
(6, 'repair_history', '维修历史',   'text',   NULL,                                                  0, 0, 40,  NULL, '无拆修/更换过部件等'),
(6, 'accessories',    '配件清单',   'text',   NULL,                                                  0, 0, 50,  NULL, '充电器、包装盒等');

-- ============================================================
-- 7. 回填现有 SPU 的 category_id（全部归为手机类目）
-- ============================================================
UPDATE `phone_spu` SET `category_id` = 1 WHERE `category_id` IS NULL;

-- ============================================================
-- 8. 为非手机类目插入 SPU 测试数据（让前端品牌树能展示）
-- ============================================================

-- 相机类目 SPU
INSERT INTO `phone_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Canon',   'EOS R6 Mark II',   4, 1),
('Canon',   'EOS R5',           4, 1),
('Nikon',   'Z8',               4, 1),
('Sony',    'A7 IV',            4, 1),
('Sony',    'A7C II',           4, 1);

-- 相机类目 SKU 模板（color + lens_type 维度）
INSERT INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `sku_specs`, `status`) VALUES
((SELECT id FROM phone_spu WHERE brand='Canon' AND model='EOS R6 Mark II' AND category_id=4), '黑色', '', '', '', '{"color":"黑色","lens_type":"机身"}', 1),
((SELECT id FROM phone_spu WHERE brand='Canon' AND model='EOS R6 Mark II' AND category_id=4), '黑色', '', '', '', '{"color":"黑色","lens_type":"RF 24-105mm f/4L"}', 1),
((SELECT id FROM phone_spu WHERE brand='Sony'  AND model='A7 IV'           AND category_id=4), '黑色', '', '', '', '{"color":"黑色","lens_type":"机身"}', 1),
((SELECT id FROM phone_spu WHERE brand='Sony'  AND model='A7 IV'           AND category_id=4), '银色', '', '', '', '{"color":"银色","lens_type":"机身"}', 1);

-- 笔记本电脑类目 SPU
INSERT INTO `phone_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Apple',   'MacBook Pro 14 M3',      3, 1),
('Apple',   'MacBook Air 13 M3',      3, 1),
('Lenovo',  'ThinkPad X1 Carbon',     3, 1),
('Dell',    'XPS 15',                 3, 1);

-- 平板类目 SPU
INSERT INTO `phone_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Apple',   'iPad Pro M4',       2, 1),
('Apple',   'iPad Air M2',      2, 1),
('Samsung', 'Galaxy Tab S9',    2, 1);

-- 智能手表类目 SPU
INSERT INTO `phone_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Apple',   'Apple Watch Ultra 2', 5, 1),
('Apple',   'Apple Watch Series 9', 5, 1),
('Samsung', 'Galaxy Watch 6',      5, 1);
