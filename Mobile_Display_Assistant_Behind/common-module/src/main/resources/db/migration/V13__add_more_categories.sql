-- V13: 新增耳机、无人机、智能手环品类，相机品类补充 DJI 品牌

-- ============================================================
-- 1. 新增品类
-- ============================================================
INSERT INTO `category` (`id`, `name`, `icon`, `sort_order`, `status`) VALUES
(7, '耳机',     NULL, 15, 1),
(8, '无人机',   NULL, 45, 1),
(9, '智能手环', NULL, 55, 1);

-- ============================================================
-- 2. 耳机品类属性配置
-- ============================================================

-- 耳机 SKU 维度属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(7, 'color',         '颜色',       'picker', '["白色","黑色","银色","蓝色","粉色","紫色","绿色","红色","午夜色","星光色"]', 1, 1, 10, '请选择颜色'),
(7, 'headphone_type','耳机类型',   'picker', '["入耳式","头戴式","半入耳式","骨传导","挂耳式"]',                           1, 1, 20, '请选择类型'),
(7, 'connectivity',  '连接方式',   'picker', '["蓝牙","有线","蓝牙+有线"]',                                              1, 1, 30, '请选择连接方式');

-- 耳机补充属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(7, 'battery_health',  '续航状态',   'text',   NULL,                                                                              0, 0, 40, '如：满电续航约6小时'),
(7, 'body_condition',  '外观状况',   'picker', '["完好无痕","轻微使用痕迹","明显磨损","严重损坏"]',                              0, 0, 50, '请选择'),
(7, 'warranty_status', '保修状态',   'picker', '["在保","已过保","无保修"]',                                                    0, 0, 60, '请选择'),
(7, 'repair_history',  '维修历史',   'text',   NULL,                                                                              0, 0, 70, '无拆修/换过耳罩等'),
(7, 'accessories',     '配件清单',   'text',   NULL,                                                                              0, 0, 80, '充电线、收纳盒等');

-- ============================================================
-- 3. 无人机品类属性配置
-- ============================================================

-- 无人机 SKU 维度属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(8, 'color',         '颜色',       'picker', '["白色","黑色","灰色"]',                          1, 1, 10, '请选择颜色'),
(8, 'model_variant', '版本',       'picker', '["标准版","畅飞套装","带屏遥控版","DJI RC Pro版"]', 1, 1, 20, '请选择版本');

-- 无人机补充属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `unit`, `placeholder`) VALUES
(8, 'flight_hours',    '飞行时长',   'number', NULL,                                                                              0, 0, 30, '小时', '累计飞行小时数'),
(8, 'battery_count',   '电池数量',   'number', NULL,                                                                              0, 0, 40, '块',   '包含的电池数量'),
(8, 'body_condition',  '机身状况',   'picker', '["完好无痕","轻微使用痕迹","明显磨损","桨叶磨损","严重损坏"]',                      0, 0, 50, NULL, '请选择'),
(8, 'warranty_status', '保修状态',   'picker', '["在保","已过保","DJI Care","无保修"]',                                           0, 0, 60, NULL, '请选择'),
(8, 'repair_history',  '维修历史',   'text',   NULL,                                                                              0, 0, 70, NULL, '无维修/换过电机等'),
(8, 'accessories',     '配件清单',   'text',   NULL,                                                                              0, 0, 80, NULL, '遥控器、充电管家、桨叶等');

-- ============================================================
-- 4. 智能手环品类属性配置
-- ============================================================

-- 智能手环 SKU 维度属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(9, 'color',        '颜色',       'picker', '["黑色","白色","蓝色","粉色","绿色","紫色","金色","银色"]', 1, 1, 10, '请选择颜色'),
(9, 'band_type',    '表带类型',   'picker', '["硅胶表带","编织表带","皮质表带","不锈钢表带","尼龙表带"]',  1, 1, 20, '请选择表带'),
(9, 'connectivity', '连接方式',   'picker', '["蓝牙","NFC+蓝牙"]',                                      1, 1, 30, '请选择连接方式');

-- 智能手环补充属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `placeholder`) VALUES
(9, 'battery_health',  '续航状态',   'text',   NULL,                                                                              0, 0, 40, '如：满电续航约14天'),
(9, 'screen_condition', '屏幕状况',  'picker', '["无划痕","轻微划痕","明显划痕","碎裂/缺角"]',                                    0, 0, 50, '请选择'),
(9, 'body_condition',  '外观状况',   'picker', '["完好无痕","轻微使用痕迹","明显磨损","严重损坏"]',                                 0, 0, 60, '请选择'),
(9, 'warranty_status', '保修状态',   'picker', '["在保","已过保","无保修"]',                                                         0, 0, 70, '请选择'),
(9, 'repair_history',  '维修历史',   'text',   NULL,                                                                              0, 0, 80, '无拆修/换过表带等');

-- 所有新品类的官方指导价属性
INSERT INTO `category_attribute` (`category_id`, `attr_key`, `attr_name`, `input_type`, `options`, `is_sku_attr`, `is_required`, `sort_order`, `unit`, `placeholder`) VALUES
(7, 'original_price', '官方指导价', 'number', NULL, 0, 0, 5, '¥', '新机官方价格（选填）'),
(8, 'original_price', '官方指导价', 'number', NULL, 0, 0, 5, '¥', '新机官方价格（选填）'),
(9, 'original_price', '官方指导价', 'number', NULL, 0, 0, 5, '¥', '新机官方价格（选填）');

-- ============================================================
-- 5. 为新品类插入 SPU 种子数据
-- ============================================================

-- 耳机类目 SPU
INSERT INTO `product_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Apple',  'AirPods Pro 2',        7, 1),
('Apple',  'AirPods Max',          7, 1),
('Sony',   'WH-1000XM5',          7, 1),
('Sony',   'WF-1000XM5',          7, 1),
('Bose',   'QuietComfort Ultra',   7, 1),
('Huawei', 'FreeBuds Pro 3',      7, 1),
('JBL',    'Tune 770NC',          7, 1),
('JBL',    'Tour Pro 2',          7, 1);

-- 无人机类目 SPU
INSERT INTO `product_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('DJI', 'Mini 4 Pro',     8, 1),
('DJI', 'Air 3',          8, 1),
('DJI', 'Mavic 3 Pro',    8, 1),
('DJI', 'Avata 2',        8, 1),
('DJI', 'Neo',            8, 1);

-- 智能手环类目 SPU
INSERT INTO `product_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('Xiaomi',  'Smart Band 8',     9, 1),
('Huawei',  'Band 8',           9, 1),
('Samsung', 'Galaxy Fit3',      9, 1),
('OPPO',    'Band 2',           9, 1),
('Xiaomi',  'Smart Band 9',     9, 1);

-- ============================================================
-- 6. 为现有相机品类补充 DJI 和 GoPro 品牌 SPU
-- ============================================================
INSERT INTO `product_spu` (`brand`, `model`, `category_id`, `status`) VALUES
('DJI',    'Osmo Action 4',     4, 1),
('DJI',    'Osmo Pocket 3',     4, 1),
('GoPro',  'Hero 12 Black',     4, 1);
