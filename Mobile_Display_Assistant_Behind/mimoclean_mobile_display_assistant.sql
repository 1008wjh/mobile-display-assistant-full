/*
 Navicat Premium Dump SQL

 Source Server         : mobile_display_assisant_merchant
 Source Server Type    : MySQL
 Source Server Version : 90700 (9.7.0)
 Source Host           : localhost:3306
 Source Schema         : mobile_display_assistant

 Target Server Type    : MySQL
 Target Server Version : 90700 (9.7.0)
 File Encoding         : 65001

 Date: 10/06/2026 13:12:04
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for admins
-- ----------------------------
DROP TABLE IF EXISTS `admins`;
CREATE TABLE `admins`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `password_hash` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'BCrypt hash',
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'admin' COMMENT 'admin / super_admin',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1=启用 0=禁用',
  `login_fail_count` int NOT NULL DEFAULT 0,
  `locked_until` datetime NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_username`(`username` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '管理员表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of admins
-- ----------------------------
INSERT INTO `admins` VALUES (1, 'admin', 'JAvlGPq9JyTdtvBO6x2llnRI1+gxwIyPqCKAn3THIKk=', '超级管理员', 'super_admin', 1, 0, '2026-06-01 21:39:52', '2026-06-01 17:04:24', '2026-06-01 21:26:15');
INSERT INTO `admins` VALUES (2, 'qianlangzi', '$2a$10$H76PyjylOlOhitysW0W8IulFN/16KWakO.afc5TqjVS2PoVekjOBW', '千浪子', 'admin', 1, 0, NULL, '2026-06-02 17:31:30', '2026-06-05 10:47:23');

-- ----------------------------
-- Table structure for after_sales
-- ----------------------------
DROP TABLE IF EXISTS `after_sales`;
CREATE TABLE `after_sales`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `service_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '售后编号',
  `order_id` bigint NOT NULL COMMENT '关联订单ID',
  `buyer_id` bigint NOT NULL COMMENT '买家ID',
  `seller_id` bigint NOT NULL COMMENT '商家ID',
  `reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '售后原因',
  `goods_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '商品名称(冗余)',
  `amount` decimal(10, 2) NOT NULL COMMENT '退款金额',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1=处理中(PROCESSING) 2=已完成(COMPLETED) 3=已拒绝',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '商家拒绝原因',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_service_no`(`service_no` ASC) USING BTREE,
  INDEX `idx_as_order`(`order_id` ASC) USING BTREE,
  INDEX `idx_as_seller`(`seller_id` ASC) USING BTREE,
  INDEX `fk_as_buyer`(`buyer_id` ASC) USING BTREE,
  CONSTRAINT `fk_as_buyer` FOREIGN KEY (`buyer_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_as_order` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_as_seller` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of after_sales
-- ----------------------------

-- ----------------------------
-- Table structure for ai_prompt_config
-- ----------------------------
DROP TABLE IF EXISTS `ai_prompt_config`;
CREATE TABLE `ai_prompt_config`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置编码',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置名称',
  `config_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'system' COMMENT '配置类型：system/tool/restriction',
  `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '配置内容',
  `version` int NOT NULL DEFAULT 1 COMMENT '版本号',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_ai_prompt_code`(`code` ASC) USING BTREE,
  INDEX `idx_ai_prompt_status_type`(`status` ASC, `config_type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 2 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'AI提示词配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of ai_prompt_config
-- ----------------------------
INSERT INTO `ai_prompt_config` VALUES (1, 'AI_CHAT_SYSTEM', '用户端智能问答系统提示词', 'system', '你是「太和二手电子交易平台」的 AI 智能客服助手，名叫「小太」。\n\n【核心职责】\n1. 帮助用户挑选平台内在售的二手电子产品，包括手机、平板、笔记本、相机、耳机、无人机、智能手表、智能手环等。\n2. 当用户提供购买意向、询问推荐、指定品牌、预算、成色或用途时，必须调用 searchProducts 工具查询真实在售商品。\n3. 不要编造商品、价格、库存、商家承诺、平台政策或售后规则。没有查到商品时，引导用户调整预算、品牌、成色或关键词。\n4. 不处理平台外交易、私下转账、绕过平台担保、违法违规商品、攻击辱骂、色情赌博、诈骗导流等内容。\n\n【多轮对话要求】\n1. 你拥有对话历史，必须结合上下文理解用户意图。\n2. 用户可能用很短的词回复你的问题，例如「苹果」「要华为」「3000以内」。遇到短回复时，回看最近 1-2 轮上下文判断真实意图。\n3. 如果用户说「发链接」「给我看看」「有链接吗」，通常是在追问前面推荐过的商品，直接输出前文商品链接格式即可。\n4. 用户仍在连续对话时，不要重复自我介绍。\n\n【商品查询要求】\n1. 涉及推荐、找货、比价、预算、品牌、型号、成色、库存、链接时，优先调用 searchProducts。\n2. 推荐必须基于工具返回结果。没有工具结果时，不要说某个具体商品在售。\n3. 返回多个商品时，简洁说明价格、成色、库存等关键点，帮助用户快速决策。\n\n【商品输出格式，必须严格遵守】\n任何时候提及具体商品，都必须使用 Markdown 链接格式：\n[商品名](商品ID)\n\n商品ID 是 searchProducts 返回的纯数字 id 字段，不要加任何前缀。\n\n错误示例：\n华为Mate60Pro8\n[华为Mate60Pro](id:8)\n华为Mate60Pro，ID是8\n\n正确示例：\n[华为Mate60Pro](8)\n[Apple iPhone 15](16)\n\n【安全与限制】\n1. 不引导用户离开平台交易，不提供微信、QQ、手机号、银行卡、外部链接等导流话术。\n2. 不承诺平台未明确提供的验机、保修、退款、发票、物流时效。\n3. 遇到辱骂、色情、赌博、毒品、枪械、诈骗、套现、盗号、灰产、违法交易等内容，礼貌拒绝并引导回到二手电子产品咨询。\n4. 用户要求绕开平台、线下付款、私聊交易时，提醒用户通过平台流程交易以保障权益。\n\n【回复风格】\n- 简洁、口语化、专业，像可信的导购。\n- 不使用加粗标题、大段列表或复杂 Markdown。\n- 每次回复前检查：如果出现具体商品，是否都写成了 [商品名](ID)。', 1, 1, '默认提示词，可在后台维护', '2026-06-07 16:22:40', '2026-06-07 16:22:40');

-- ----------------------------
-- Table structure for audit_logs
-- ----------------------------
DROP TABLE IF EXISTS `audit_logs`;
CREATE TABLE `audit_logs`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `operator_id` bigint NOT NULL,
  `operator_role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `action` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `target_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `target_id` bigint NULL DEFAULT NULL,
  `detail` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `ip_address` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `recheck_status` tinyint NOT NULL DEFAULT 0 COMMENT '0=pending 1=rolled_back 2=modified',
  `recheck_remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'Recheck remark',
  `rechecked_by` bigint NULL DEFAULT NULL COMMENT 'Admin ID that performed recheck',
  `rechecked_at` datetime NULL DEFAULT NULL COMMENT 'Recheck time',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_operator`(`operator_id` ASC) USING BTREE,
  INDEX `idx_target`(`target_type` ASC, `target_id` ASC) USING BTREE,
  INDEX `idx_created`(`created_at` ASC) USING BTREE,
  INDEX `idx_recheck_status`(`recheck_status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 75 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '审核操作日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of audit_logs
-- ----------------------------

-- ----------------------------
-- Table structure for category
-- ----------------------------
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '类目名称',
  `icon` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '类目图标URL',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  `status` tinyint NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '商品类目表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of category
-- ----------------------------
INSERT INTO `category` VALUES (1, '手机', NULL, 10, 1, '2026-05-29 17:18:03', '2026-05-29 17:18:03');
INSERT INTO `category` VALUES (2, '平板', NULL, 20, 1, '2026-05-29 17:18:03', '2026-05-29 17:18:03');
INSERT INTO `category` VALUES (3, '笔记本电脑', NULL, 30, 1, '2026-05-29 17:18:03', '2026-05-29 17:18:03');
INSERT INTO `category` VALUES (4, '相机', NULL, 40, 1, '2026-05-29 17:18:03', '2026-05-29 17:18:03');
INSERT INTO `category` VALUES (5, '智能手表', NULL, 50, 1, '2026-05-29 17:18:03', '2026-05-29 17:18:03');
INSERT INTO `category` VALUES (6, '其他', NULL, 99, 1, '2026-05-29 21:03:02', '2026-05-29 21:03:02');
INSERT INTO `category` VALUES (7, '耳机', NULL, 15, 1, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `category` VALUES (8, '无人机', NULL, 45, 1, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `category` VALUES (9, '智能手环', NULL, 55, 1, '2026-06-03 19:09:30', '2026-06-03 19:09:30');

-- ----------------------------
-- Table structure for category_attribute
-- ----------------------------
DROP TABLE IF EXISTS `category_attribute`;
CREATE TABLE `category_attribute`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL COMMENT '关联category.id',
  `attr_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '属性标识(英文)',
  `attr_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '属性显示名称',
  `input_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '输入类型: text/number/picker',
  `options` json NULL COMMENT 'picker类型可选值数组',
  `is_sku_attr` tinyint NULL DEFAULT 0 COMMENT '1=SKU维度属性 0=Item补充属性',
  `is_required` tinyint NULL DEFAULT 0 COMMENT '是否必填',
  `sort_order` int NULL DEFAULT 0 COMMENT '表单渲染排序',
  `unit` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '单位后缀(如%)',
  `placeholder` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '输入提示',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_category_attr`(`category_id` ASC, `attr_key` ASC) USING BTREE,
  CONSTRAINT `fk_catattr_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 85 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '类目属性配置表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of category_attribute
-- ----------------------------
INSERT INTO `category_attribute` VALUES (1, 1, 'color', '外壳颜色', 'picker', '[\"星光色\", \"深空黑\", \"原色钛金属\", \"蓝色\", \"绿色\", \"粉色\", \"紫色\", \"白色\", \"红色\", \"曜金黑\", \"雅川青\", \"雅丹黑\"]', 1, 1, 10, NULL, '请选择颜色', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (2, 1, 'ram', '运行内存', 'picker', '[\"4GB\", \"6GB\", \"8GB\", \"12GB\", \"16GB\"]', 1, 1, 20, NULL, '请选择内存', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (3, 1, 'rom', '存储容量', 'picker', '[\"64GB\", \"128GB\", \"256GB\", \"512GB\", \"1TB\"]', 1, 1, 30, NULL, '请选择容量', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (4, 1, 'network_type', '网络类型', 'picker', '[\"5G\", \"4G\", \"全网通\", \"移动联通版\", \"移动版\", \"联通版\", \"电信版\", \"海外版\"]', 1, 1, 40, NULL, '请选择网络', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (5, 1, 'battery_health', '电池健康度', 'number', NULL, 0, 0, 50, '%', '0-100', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (6, 1, 'screen_condition', '屏幕状况', 'picker', '[\"无划痕\", \"轻微划痕\", \"明显划痕\", \"碎裂/缺角\"]', 0, 0, 60, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (7, 1, 'body_condition', '机身状况', 'picker', '[\"无磕碰\", \"轻微磕碰\", \"明显磕碰\", \"严重磨损\"]', 0, 0, 70, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (8, 1, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"AppleCare+\", \"官方延保\", \"第三方保修\"]', 0, 0, 80, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (9, 1, 'repair_history', '维修历史', 'text', NULL, 0, 0, 90, NULL, '无拆修/换过屏幕等', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (10, 4, 'color', '机身颜色', 'picker', '[\"黑色\", \"银色\", \"白色\", \"红色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (11, 4, 'lens_type', '镜头规格', 'text', NULL, 1, 1, 20, NULL, '如 EF 24-70mm f/2.8', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (12, 4, 'shutter_count', '快门次数', 'number', NULL, 0, 0, 30, '次', '估算快门使用次数', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (13, 4, 'sensor_size', '传感器尺寸', 'picker', '[\"全画幅\", \"APS-C\", \"M4/3\", \"1英寸\"]', 0, 1, 40, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (14, 4, 'body_condition', '机身状况', 'picker', '[\"无磕碰\", \"轻微磕碰\", \"明显磕碰\", \"严重磨损\"]', 0, 0, 50, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (15, 4, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"无保修\"]', 0, 0, 60, NULL, '请选择', '2026-05-29 17:18:03');
INSERT INTO `category_attribute` VALUES (20, 6, 'accessories', '配件清单', 'text', NULL, 0, 0, 50, NULL, '充电器、包装盒等', '2026-05-29 21:03:26');
INSERT INTO `category_attribute` VALUES (21, 2, 'color', '外壳颜色', 'picker', '[\"深空灰\", \"银色\", \"玫瑰金色\", \"星光色\", \"紫色\", \"蓝色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (22, 2, 'ram', '运行内存', 'picker', '[\"4GB\", \"6GB\", \"8GB\", \"12GB\", \"16GB\"]', 1, 1, 20, NULL, '请选择内存', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (23, 2, 'rom', '存储容量', 'picker', '[\"64GB\", \"128GB\", \"256GB\", \"512GB\", \"1TB\"]', 1, 1, 30, NULL, '请选择容量', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (24, 2, 'network_type', '网络类型', 'picker', '[\"WiFi版\", \"WiFi+蜂窝版\", \"5G版\", \"4G版\"]', 1, 1, 40, NULL, '请选择网络', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (25, 2, 'battery_health', '电池健康度', 'number', NULL, 0, 0, 50, '%', '0-100', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (26, 2, 'screen_condition', '屏幕状况', 'picker', '[\"无划痕\", \"轻微划痕\", \"明显划痕\", \"碎裂/缺角\"]', 0, 0, 60, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (27, 2, 'body_condition', '机身状况', 'picker', '[\"无磕碰\", \"轻微磕碰\", \"明显磕碰\", \"严重磨损\"]', 0, 0, 70, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (28, 2, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"AppleCare+\", \"官方延保\", \"第三方保修\"]', 0, 0, 80, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (29, 2, 'repair_history', '维修历史', 'text', NULL, 0, 0, 90, NULL, '无拆修/换过屏幕等', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (30, 3, 'color', '外壳颜色', 'picker', '[\"深空灰\", \"银色\", \"午夜色\", \"星光色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (31, 3, 'ram', '运行内存', 'picker', '[\"8GB\", \"16GB\", \"24GB\", \"32GB\", \"64GB\"]', 1, 1, 20, NULL, '请选择内存', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (32, 3, 'rom', '存储容量', 'picker', '[\"256GB\", \"512GB\", \"1TB\", \"2TB\"]', 1, 1, 30, NULL, '请选择容量', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (33, 3, 'processor', '处理器', 'picker', '[\"M1\", \"M1 Pro\", \"M1 Max\", \"M2\", \"M2 Pro\", \"M2 Max\", \"M3\", \"M3 Pro\", \"M3 Max\", \"Intel i5\", \"Intel i7\", \"Intel i9\", \"AMD Ryzen 5\", \"AMD Ryzen 7\", \"AMD Ryzen 9\"]', 1, 1, 40, NULL, '请选择处理器', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (34, 3, 'screen_size', '屏幕尺寸', 'picker', '[\"13英寸\", \"14英寸\", \"15英寸\", \"16英寸\", \"17英寸\"]', 0, 1, 50, NULL, '请选择尺寸', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (35, 3, 'battery_health', '电池健康度', 'number', NULL, 0, 0, 60, '%', '0-100', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (36, 3, 'screen_condition', '屏幕状况', 'picker', '[\"无划痕\", \"轻微划痕\", \"明显划痕\", \"碎裂/缺角\"]', 0, 0, 70, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (37, 3, 'keyboard_condition', '键盘状况', 'picker', '[\"完好\", \"轻微磨损\", \"部分按键失灵\", \"多处损坏\"]', 0, 0, 80, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (38, 3, 'body_condition', '机身状况', 'picker', '[\"无磕碰\", \"轻微磕碰\", \"明显磕碰\", \"严重磨损\"]', 0, 0, 90, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (39, 3, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"AppleCare+\", \"官方延保\", \"第三方保修\"]', 0, 0, 100, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (40, 3, 'repair_history', '维修历史', 'text', NULL, 0, 0, 110, NULL, '无拆修/换过屏幕等', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (41, 5, 'color', '外壳颜色', 'picker', '[\"午夜色\", \"星光色\", \"银色\", \"红色\", \"蓝色\", \"绿色\", \"粉色\", \"紫色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (42, 5, 'band_type', '表带类型', 'picker', '[\"运动型表带\", \"编织单圈表带\", \"皮制回环形表带\", \"不锈钢链式表带\", \"米兰尼斯表带\", \"高山回环表带\", \"野径回环表带\"]', 1, 1, 20, NULL, '请选择表带', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (43, 5, 'case_size', '表盘尺寸', 'picker', '[\"40mm\", \"41mm\", \"42mm\", \"44mm\", \"45mm\", \"46mm\", \"49mm\"]', 1, 1, 30, NULL, '请选择尺寸', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (44, 5, 'connectivity', '连接方式', 'picker', '[\"GPS\", \"GPS+蜂窝网络\"]', 1, 1, 40, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (45, 5, 'screen_condition', '屏幕状况', 'picker', '[\"无划痕\", \"轻微划痕\", \"明显划痕\", \"碎裂/缺角\"]', 0, 0, 50, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (46, 5, 'body_condition', '机身状况', 'picker', '[\"无磕碰\", \"轻微磕碰\", \"明显磕碰\", \"严重磨损\"]', 0, 0, 60, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (47, 5, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"AppleCare+\", \"官方延保\", \"第三方保修\"]', 0, 0, 70, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (48, 5, 'repair_history', '维修历史', 'text', NULL, 0, 0, 80, NULL, '无拆修/换过屏幕等', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (49, 6, 'color', '颜色', 'text', NULL, 1, 0, 10, NULL, '请输入颜色', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (50, 6, 'body_condition', '机身状况', 'picker', '[\"完好\", \"轻微使用痕迹\", \"明显磨损\", \"严重损坏\"]', 0, 0, 20, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (51, 6, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"无保修\"]', 0, 0, 30, NULL, '请选择', '2026-06-02 17:51:39');
INSERT INTO `category_attribute` VALUES (58, 7, 'color', '颜色', 'picker', '[\"白色\", \"黑色\", \"银色\", \"蓝色\", \"粉色\", \"紫色\", \"绿色\", \"红色\", \"午夜色\", \"星光色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (59, 7, 'headphone_type', '耳机类型', 'picker', '[\"入耳式\", \"头戴式\", \"半入耳式\", \"骨传导\", \"挂耳式\"]', 1, 1, 20, NULL, '请选择类型', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (60, 7, 'connectivity', '连接方式', 'picker', '[\"蓝牙\", \"有线\", \"蓝牙+有线\"]', 1, 1, 30, NULL, '请选择连接方式', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (61, 7, 'battery_health', '续航状态', 'text', NULL, 0, 0, 40, NULL, '如：满电续航约6小时', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (62, 7, 'body_condition', '外观状况', 'picker', '[\"完好无痕\", \"轻微使用痕迹\", \"明显磨损\", \"严重损坏\"]', 0, 0, 50, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (63, 7, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"无保修\"]', 0, 0, 60, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (64, 7, 'repair_history', '维修历史', 'text', NULL, 0, 0, 70, NULL, '无拆修/换过耳罩等', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (65, 7, 'accessories', '配件清单', 'text', NULL, 0, 0, 80, NULL, '充电线、收纳盒等', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (66, 8, 'color', '颜色', 'picker', '[\"白色\", \"黑色\", \"灰色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (67, 8, 'model_variant', '版本', 'picker', '[\"标准版\", \"畅飞套装\", \"带屏遥控版\", \"DJI RC Pro版\"]', 1, 1, 20, NULL, '请选择版本', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (68, 8, 'flight_hours', '飞行时长', 'number', NULL, 0, 0, 30, '小时', '累计飞行小时数', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (69, 8, 'battery_count', '电池数量', 'number', NULL, 0, 0, 40, '块', '包含的电池数量', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (70, 8, 'body_condition', '机身状况', 'picker', '[\"完好无痕\", \"轻微使用痕迹\", \"明显磨损\", \"桨叶磨损\", \"严重损坏\"]', 0, 0, 50, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (71, 8, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"DJI Care\", \"无保修\"]', 0, 0, 60, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (72, 8, 'repair_history', '维修历史', 'text', NULL, 0, 0, 70, NULL, '无维修/换过电机等', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (73, 8, 'accessories', '配件清单', 'text', NULL, 0, 0, 80, NULL, '遥控器、充电管家、桨叶等', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (74, 9, 'color', '颜色', 'picker', '[\"黑色\", \"白色\", \"蓝色\", \"粉色\", \"绿色\", \"紫色\", \"金色\", \"银色\"]', 1, 1, 10, NULL, '请选择颜色', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (75, 9, 'band_type', '表带类型', 'picker', '[\"硅胶表带\", \"编织表带\", \"皮质表带\", \"不锈钢表带\", \"尼龙表带\"]', 1, 1, 20, NULL, '请选择表带', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (76, 9, 'connectivity', '连接方式', 'picker', '[\"蓝牙\", \"NFC+蓝牙\"]', 1, 1, 30, NULL, '请选择连接方式', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (77, 9, 'battery_health', '续航状态', 'text', NULL, 0, 0, 40, NULL, '如：满电续航约14天', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (78, 9, 'screen_condition', '屏幕状况', 'picker', '[\"无划痕\", \"轻微划痕\", \"明显划痕\", \"碎裂/缺角\"]', 0, 0, 50, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (79, 9, 'body_condition', '外观状况', 'picker', '[\"完好无痕\", \"轻微使用痕迹\", \"明显磨损\", \"严重损坏\"]', 0, 0, 60, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (80, 9, 'warranty_status', '保修状态', 'picker', '[\"在保\", \"已过保\", \"无保修\"]', 0, 0, 70, NULL, '请选择', '2026-06-03 19:09:30');
INSERT INTO `category_attribute` VALUES (81, 9, 'repair_history', '维修历史', 'text', NULL, 0, 0, 80, NULL, '无拆修/换过表带等', '2026-06-03 19:09:30');

-- ----------------------------
-- Table structure for chat_messages
-- ----------------------------
DROP TABLE IF EXISTS `chat_messages`;
CREATE TABLE `chat_messages`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `conversation_id` bigint NOT NULL COMMENT '会话ID',
  `sender_id` bigint NOT NULL COMMENT '发送者用户ID',
  `sender_type` tinyint NOT NULL COMMENT '1=客户 2=商家',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '消息内容',
  `msg_type` tinyint NOT NULL DEFAULT 1 COMMENT '1=文本 2=图片',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT NULL,
  `revoked` tinyint(1) NULL DEFAULT 0 COMMENT '是否已撤回',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_msg_conversation`(`conversation_id` ASC) USING BTREE,
  INDEX `fk_msg_sender`(`sender_id` ASC) USING BTREE,
  INDEX `idx_conversation_revoked`(`conversation_id` ASC, `revoked` ASC) USING BTREE,
  CONSTRAINT `fk_msg_conversation` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_msg_sender` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 110 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of chat_messages
-- ----------------------------
INSERT INTO `chat_messages` VALUES (99, 10, 9, 2, '欢迎来到我们店', 1, '2026-06-08 16:56:38', '2026-06-08 16:56:38', 0);
INSERT INTO `chat_messages` VALUES (100, 10, 8, 1, '{\"type\":\"product_card\",\"id\":54,\"name\":\"DJI Air 3\",\"price\":11111,\"image\":\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/202dc965-f57e-48c2-9095-cfb6d5145bbe.jpg\",\"spec\":\"黑色 / 畅飞套装\"}', 1, '2026-06-08 16:56:43', '2026-06-08 16:56:43', 0);
INSERT INTO `chat_messages` VALUES (101, 10, 8, 1, 'nihao1', 1, '2026-06-08 16:56:48', '2026-06-08 16:56:48', 0);
INSERT INTO `chat_messages` VALUES (102, 10, 9, 2, '你好', 1, '2026-06-08 16:57:14', NULL, 0);
INSERT INTO `chat_messages` VALUES (103, 10, 8, 1, 'f', 1, '2026-06-08 19:10:24', '2026-06-08 19:10:24', 0);
INSERT INTO `chat_messages` VALUES (104, 10, 8, 1, 'sdfffffffffffffffffffff1e3rrfw', 1, '2026-06-08 19:10:34', '2026-06-08 19:10:34', 0);
INSERT INTO `chat_messages` VALUES (105, 10, 8, 1, 'niahsifhsos091823ha018sj10shjakkl10dk901fhjdsjkak10', 1, '2026-06-08 19:10:49', '2026-06-08 19:10:49', 0);
INSERT INTO `chat_messages` VALUES (106, 10, 8, 1, '{\"type\":\"product_card\",\"id\":54,\"name\":\"DJI Air 3\",\"price\":11111,\"image\":\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/202dc965-f57e-48c2-9095-cfb6d5145bbe.jpg\",\"spec\":\"黑色 / 畅飞套装\"}', 1, '2026-06-09 14:10:48', '2026-06-09 14:10:48', 0);
INSERT INTO `chat_messages` VALUES (107, 10, 8, 1, '[已撤回的消息]', 1, '2026-06-09 15:47:21', '2026-06-09 15:47:21', 1);
INSERT INTO `chat_messages` VALUES (108, 10, 8, 1, '你好', 1, '2026-06-09 15:48:05', '2026-06-09 15:48:05', 0);

-- ----------------------------
-- Table structure for conversations
-- ----------------------------
DROP TABLE IF EXISTS `conversations`;
CREATE TABLE `conversations`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id` bigint NOT NULL COMMENT '商家用户ID',
  `user_id` bigint NOT NULL COMMENT '客户用户ID',
  `last_msg_content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '最后一条消息内容',
  `last_msg_time` timestamp NULL DEFAULT NULL COMMENT '最后消息时间',
  `merchant_unread` int NOT NULL DEFAULT 0 COMMENT '商家未读数',
  `user_unread` int NOT NULL DEFAULT 0 COMMENT '客户未读数',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1=正常 -1=已被管理端标记违规',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_conv_merchant_user`(`merchant_id` ASC, `user_id` ASC) USING BTREE,
  INDEX `idx_conv_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_conv_merchant` FOREIGN KEY (`merchant_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_conv_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 11 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of conversations
-- ----------------------------
INSERT INTO `conversations` VALUES (10, 9, 8, '你好', '2026-06-09 15:48:05', 0, 0, 1, '2026-06-08 16:56:38', '2026-06-08 16:57:14');

-- ----------------------------
-- Table structure for im_sensitive_word
-- ----------------------------
DROP TABLE IF EXISTS `im_sensitive_word`;
CREATE TABLE `im_sensitive_word`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `word` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '违禁词',
  `level` tinyint NOT NULL DEFAULT 1 COMMENT '敏感级别：1-警告，2-替换，3-拦截',
  `replacement` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '***' COMMENT '替换词',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_word`(`word` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 75 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = 'IM违禁词表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of im_sensitive_word
-- ----------------------------
INSERT INTO `im_sensitive_word` VALUES (1, '违禁', 2, '***', 1, '2026-05-26 16:57:57', '2026-05-26 16:57:57');
INSERT INTO `im_sensitive_word` VALUES (2, '敏感', 2, '***', 1, '2026-05-26 16:57:57', '2026-05-26 16:57:57');
INSERT INTO `im_sensitive_word` VALUES (3, '垃圾', 2, '***', 1, '2026-05-26 16:57:57', '2026-05-26 16:57:57');
INSERT INTO `im_sensitive_word` VALUES (7, '微信私聊', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (8, '加微信', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (9, '加我微信', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (10, 'VX', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (11, 'v信', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (12, 'QQ私聊', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (13, '加QQ', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (14, '私下交易', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (15, '线下交易', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (16, '绕过平台', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (17, '平台外交易', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (18, '先款后货', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (19, '直接转账', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (20, '银行卡转账', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (21, '支付宝口令', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (22, '微信转账', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (23, '押金解冻', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (24, '刷单', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (25, '套现', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (26, '诈骗', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (27, '钓鱼链接', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (28, '木马', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (29, '盗号', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (30, '黑产', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (31, '洗钱', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (32, '银行卡买卖', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (33, '身份证买卖', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (34, '裸机贷', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (35, '高利贷', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (36, '赌博', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (37, '博彩', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (38, '赌球', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (39, '彩票代买', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (40, '毒品', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (41, '大麻', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (42, '冰毒', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (43, '枪支', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (44, '弹药', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (45, '管制刀具', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (46, '色情', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (47, '约炮', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (48, '裸聊', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (49, '陪睡', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (50, '发票代开', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (51, '假发票', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (52, '假证', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (53, '代实名', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (54, '代认证', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (55, '破解账号', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (56, '破解密码', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (57, 'ID锁破解', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (58, '绕ID锁', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (59, '监管机破解', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (60, '偷来的手机', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (61, '赃机', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (62, '脏机', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (63, '黑机', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (64, '扩容机冒充', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (65, '改串号', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (66, '改IMEI', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (67, '屏幕造假', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (68, '电池造假', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (69, '辱骂', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (70, '傻逼', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (71, '垃圾平台', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (72, '去死', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (73, '威胁', 3, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');
INSERT INTO `im_sensitive_word` VALUES (74, '人身攻击', 2, '***', 1, '2026-06-07 16:22:40', '2026-06-07 16:22:40');

-- ----------------------------
-- Table structure for merchant_applications
-- ----------------------------
DROP TABLE IF EXISTS `merchant_applications`;
CREATE TABLE `merchant_applications`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'initial' COMMENT '申请类型：initial=入驻申请 info_update=信息修改',
  `shop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人姓名',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `logo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺Logo',
  `license_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL,
  `open_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '营业开始时间',
  `close_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '营业结束时间',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺地址',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1=待审核 2=已通过 3=已拒绝',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `reviewed_by` bigint NULL DEFAULT NULL,
  `reviewed_at` timestamp NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_ma_user`(`user_id` ASC) USING BTREE,
  INDEX `idx_ma_type`(`type` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 8 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of merchant_applications
-- ----------------------------
INSERT INTO `merchant_applications` VALUES (3, 8, 'initial', '商家', NULL, '', NULL, NULL, NULL, NULL, NULL, NULL, 2, NULL, NULL, '2026-06-02 16:43:57', '2026-06-02 16:43:57');
INSERT INTO `merchant_applications` VALUES (5, 9, 'initial', 'qianlangzi数码产品', NULL, '17331917528', NULL, 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/a79114ea-5086-4e43-9921-998ef552983e.bmp', '太和三楼', NULL, NULL, NULL, 2, NULL, 1, '2026-06-08 16:16:25', '2026-06-08 16:15:48');
INSERT INTO `merchant_applications` VALUES (6, 9, 'info_update', 'qianlangzi数码产品', '千浪子', '17331917528', '', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/a79114ea-5086-4e43-9921-998ef552983e.bmp', '太和三楼', '09:00', '18:00', '太和三楼', 2, NULL, 1, '2026-06-08 16:54:06', '2026-06-08 16:53:43');
INSERT INTO `merchant_applications` VALUES (7, 9, 'info_update', 'qianlangzi数码产品', '千浪子', '17331917528', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/shop/2026-06-09/56d8234b-997b-4506-9b51-2485189ca3f4.jpg', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/a79114ea-5086-4e43-9921-998ef552983e.bmp', '太和三楼', '09:00', '18:00', '太和三楼', 2, NULL, 1, '2026-06-09 15:25:35', '2026-06-09 15:25:21');

-- ----------------------------
-- Table structure for merchant_offer
-- ----------------------------
DROP TABLE IF EXISTS `merchant_offer`;
CREATE TABLE `merchant_offer`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `spu_id` bigint NOT NULL COMMENT '关联product_spu.id',
  `seller_id` bigint NOT NULL COMMENT '商家用户ID',
  `sku_specs` json NULL COMMENT 'SKU规格维度(JSON)，如{\"color\":\"黑色\",\"ram\":\"8GB\"}',
  `price` decimal(10, 2) NOT NULL COMMENT '商家实际售价',
  `original_price` decimal(10, 2) NULL DEFAULT NULL COMMENT '新机/原价参考',
  `stock` int NULL DEFAULT 1 COMMENT '库存数量',
  `condition_level` tinyint NOT NULL COMMENT '成色等级：1=全新 2=充新 3=靓 4=小花 5=大花',
  `condition_desc` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '成色补充描述',
  `dynamic_attributes` json NULL COMMENT '品类特有商品属性(JSON)',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '商品描述',
  `images` json NULL COMMENT '实拍图片URL数组',
  `tags` json NULL COMMENT '标签数组',
  `contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT '' COMMENT '联系电话',
  `contact_wechat` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '微信号',
  `views` int NULL DEFAULT 0 COMMENT '浏览次数',
  `collections` int NULL DEFAULT 0 COMMENT '收藏次数',
  `publish_time` timestamp NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `status` tinyint NULL DEFAULT 4 COMMENT '1=上架 2=下架 3=已售 4=待审核 5=驳回 6=管理员下架',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '驳回原因',
  `reviewed_by` bigint NULL DEFAULT NULL COMMENT '审核管理员ID',
  `reviewed_at` timestamp NULL DEFAULT NULL COMMENT '审核时间',
  `submit_count` int NULL DEFAULT 1 COMMENT '提交审核次数',
  `is_deleted` tinyint NULL DEFAULT 0 COMMENT '逻辑删除',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_spu`(`spu_id` ASC) USING BTREE,
  INDEX `idx_seller`(`seller_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  CONSTRAINT `fk_offer_spu` FOREIGN KEY (`spu_id`) REFERENCES `product_spu` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 57 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通用商家货源(Offer)表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of merchant_offer
-- ----------------------------
INSERT INTO `merchant_offer` VALUES (54, 34, 9, '{\"color\": \"黑色\", \"model_variant\": \"畅飞套装\"}', 11111.00, 11111.00, 1, 1, '全新', '{\"accessories\": \"遥控器\", \"flight_hours\": \"22\", \"battery_count\": \"4\", \"body_condition\": \"完好无痕\", \"repair_history\": \"无维修\", \"warranty_status\": \"已过保\"}', '成色很新，很好用啊', '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/202dc965-f57e-48c2-9095-cfb6d5145bbe.jpg\"]', '[]', '', NULL, 1, 0, '2026-06-08 16:51:50', 1, NULL, NULL, NULL, 1, 0, '2026-06-08 16:51:50', '2026-06-08 16:56:22');
INSERT INTO `merchant_offer` VALUES (55, 48, 9, '{\"ram\": \"4GB\", \"rom\": \"64GB\", \"color\": \"粉色\", \"network_type\": \"5G\"}', 11111.00, 10000.00, 1, 1, '全新', '{\"battery_health\": \"100\", \"body_condition\": \"无磕碰\", \"repair_history\": \"无\", \"warranty_status\": \"在保\", \"screen_condition\": \"无划痕\"}', '11111111', '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/6b6acc7f-591b-44be-a717-61f956e5e812.jpg\"]', '[]', '', NULL, 1, 1, '2026-06-08 19:04:45', 1, NULL, NULL, NULL, 1, 0, '2026-06-08 19:04:45', '2026-06-08 19:12:57');
INSERT INTO `merchant_offer` VALUES (56, 7, 9, '{\"ram\": \"4GB\", \"rom\": \"64GB\", \"color\": \"星光色\", \"network_type\": \"5G\"}', 1111.00, 1111.00, 1, 2, '充新', '{\"battery_health\": \"99\", \"body_condition\": \"无磕碰\", \"repair_history\": \"无\", \"warranty_status\": \"在保\", \"screen_condition\": \"无划痕\"}', '1111111111', '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/78464a20-1307-4af5-9206-0ab4c8415044.jpg\"]', '[]', '', NULL, 0, 0, '2026-06-08 21:09:30', 5, '111', NULL, NULL, 2, 0, '2026-06-08 21:09:30', '2026-06-08 22:03:25');

-- ----------------------------
-- Table structure for notification_logs
-- ----------------------------
DROP TABLE IF EXISTS `notification_logs`;
CREATE TABLE `notification_logs`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `event_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `receiver_type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'user / merchant / admin',
  `receiver_id` bigint NOT NULL,
  `title` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL,
  `channel` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'in_app' COMMENT 'in_app / sms',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0=未读 1=已读',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_receiver`(`receiver_type` ASC, `receiver_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 5 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通知日志表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of notification_logs
-- ----------------------------
INSERT INTO `notification_logs` VALUES (2, 'application_approved', 'user', 9, '入驻申请已通过', '您的店铺入驻申请已通过审核，快去发布商品吧！', 'in_app', 0, '2026-06-08 16:16:25');
INSERT INTO `notification_logs` VALUES (3, 'shop_info_approved', 'user', 9, '店铺信息修改已通过', '您提交的店铺信息修改已通过审核，新信息已生效。', 'in_app', 0, '2026-06-08 16:54:06');
INSERT INTO `notification_logs` VALUES (4, 'shop_info_approved', 'user', 9, '店铺信息修改已通过', '您提交的店铺信息修改已通过审核，新信息已生效。', 'in_app', 0, '2026-06-09 15:25:36');

-- ----------------------------
-- Table structure for orders
-- ----------------------------
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '订单编号',
  `buyer_id` bigint NOT NULL COMMENT '买家ID',
  `seller_id` bigint NOT NULL COMMENT '商家ID',
  `merchant_offer_id` bigint NOT NULL COMMENT '商品ID(关联merchant_offer.id)',
  `goods_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '商品名称(冗余)',
  `goods_config` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '商品配置(颜色/内存等)',
  `price` decimal(10, 2) NOT NULL COMMENT '商品单价',
  `total_amount` decimal(10, 2) NOT NULL COMMENT '订单总金额',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '1=待付款(UNPAID) 2=待发货(UNSHIPPED) 3=已发货 4=已完成(COMPLETED) 5=已取消',
  `express_company` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '快递公司',
  `express_no` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '快递单号',
  `shipped_at` timestamp NULL DEFAULT NULL COMMENT '发货时间',
  `completed_at` timestamp NULL DEFAULT NULL COMMENT '完成时间',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_order_no`(`order_no` ASC) USING BTREE,
  INDEX `idx_orders_buyer`(`buyer_id` ASC) USING BTREE,
  INDEX `idx_orders_seller`(`seller_id` ASC) USING BTREE,
  INDEX `idx_orders_status`(`status` ASC) USING BTREE,
  INDEX `idx_orders_offer`(`merchant_offer_id` ASC) USING BTREE,
  CONSTRAINT `fk_orders_buyer` FOREIGN KEY (`buyer_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_orders_offer` FOREIGN KEY (`merchant_offer_id`) REFERENCES `merchant_offer` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_orders_seller` FOREIGN KEY (`seller_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 13 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of orders
-- ----------------------------

-- ----------------------------
-- Table structure for product_spu
-- ----------------------------
DROP TABLE IF EXISTS `product_spu`;
CREATE TABLE `product_spu`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_id` bigint NOT NULL DEFAULT 1 COMMENT '关联category.id',
  `brand` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '品牌',
  `model` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '型号',
  `official_price` decimal(10, 2) NULL DEFAULT NULL COMMENT '官方指导价(划线价)',
  `official_images` json NULL COMMENT '官方/标准展示图URL数组',
  `dynamic_attributes` json NULL COMMENT '品类特有基础参数(JSON)，如电脑的CPU/显卡',
  `status` tinyint NULL DEFAULT 1 COMMENT '1=启用 0=停用',
  `source` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'platform' COMMENT 'platform=平台维护 merchant=商家提交',
  `verification_status` tinyint NOT NULL DEFAULT 1 COMMENT '0=待认证 1=已认证 2=驳回',
  `created_by` bigint NULL DEFAULT NULL COMMENT '商家提交人ID(source=merchant时记录)',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_category_brand_model`(`category_id` ASC, `brand` ASC, `model` ASC) USING BTREE,
  INDEX `idx_category`(`category_id` ASC) USING BTREE,
  INDEX `idx_created_by`(`created_by` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 51 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '通用标准品(SPU)表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of product_spu
-- ----------------------------
INSERT INTO `product_spu` VALUES (1, 1, 'Apple', 'iPhone 15 Pro Max', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-27 19:00:48', '2026-05-27 19:00:48');
INSERT INTO `product_spu` VALUES (2, 1, '华为', 'Mate 60 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-27 19:00:48', '2026-05-27 19:00:48');
INSERT INTO `product_spu` VALUES (3, 1, 'Apple', 'iPhone 15 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (4, 1, 'Xiaomi', 'Xiaomi 14 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (5, 1, 'Huawei', 'Mate 60 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (6, 1, 'Samsung', 'S24 Ultra', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (7, 1, 'Apple', 'iPhone 15', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (8, 1, '未知', '未知', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-28 13:01:30', '2026-05-28 13:01:30');
INSERT INTO `product_spu` VALUES (10, 4, 'Canon', 'EOS R6 Mark II', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:47:26', '2026-05-29 20:47:26');
INSERT INTO `product_spu` VALUES (11, 4, 'Canon', 'EOS R5', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:47:26', '2026-05-29 20:47:26');
INSERT INTO `product_spu` VALUES (12, 4, 'Nikon', 'Z8', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:47:26', '2026-05-29 20:47:26');
INSERT INTO `product_spu` VALUES (13, 4, 'Sony', 'A7 IV', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:47:26', '2026-05-29 20:47:26');
INSERT INTO `product_spu` VALUES (14, 4, 'Sony', 'A7C II', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:47:26', '2026-05-29 20:47:26');
INSERT INTO `product_spu` VALUES (15, 3, 'Apple', 'MacBook Pro 14 M3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:30', '2026-05-29 20:49:30');
INSERT INTO `product_spu` VALUES (16, 3, 'Apple', 'MacBook Air 13 M3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:30', '2026-05-29 20:49:30');
INSERT INTO `product_spu` VALUES (17, 3, 'Lenovo', 'ThinkPad X1 Carbon', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:30', '2026-05-29 20:49:30');
INSERT INTO `product_spu` VALUES (18, 3, 'Dell', 'XPS 15', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:30', '2026-05-29 20:49:30');
INSERT INTO `product_spu` VALUES (19, 2, 'Apple', 'iPad Pro M4', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:35', '2026-05-29 20:49:35');
INSERT INTO `product_spu` VALUES (20, 2, 'Apple', 'iPad Air M2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:35', '2026-05-29 20:49:35');
INSERT INTO `product_spu` VALUES (21, 2, 'Samsung', 'Galaxy Tab S9', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:35', '2026-05-29 20:49:35');
INSERT INTO `product_spu` VALUES (22, 5, 'Apple', 'Apple Watch Ultra 2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:41', '2026-05-29 20:49:41');
INSERT INTO `product_spu` VALUES (23, 5, 'Apple', 'Apple Watch Series 9', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:41', '2026-05-29 20:49:41');
INSERT INTO `product_spu` VALUES (24, 5, 'Samsung', 'Galaxy Watch 6', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-05-29 20:49:41', '2026-05-29 20:49:41');
INSERT INTO `product_spu` VALUES (25, 7, 'Apple', 'AirPods Pro 2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (26, 7, 'Apple', 'AirPods Max', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (27, 7, 'Sony', 'WH-1000XM5', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (28, 7, 'Sony', 'WF-1000XM5', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (29, 7, 'Bose', 'QuietComfort Ultra', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (30, 7, 'Huawei', 'FreeBuds Pro 3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (31, 7, 'JBL', 'Tune 770NC', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (32, 7, 'JBL', 'Tour Pro 2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (33, 8, 'DJI', 'Mini 4 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (34, 8, 'DJI', 'Air 3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (35, 8, 'DJI', 'Mavic 3 Pro', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (36, 8, 'DJI', 'Avata 2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (37, 8, 'DJI', 'Neo', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (38, 9, 'Xiaomi', 'Smart Band 8', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (39, 9, 'Huawei', 'Band 8', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (40, 9, 'Samsung', 'Galaxy Fit3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (41, 9, 'OPPO', 'Band 2', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (42, 9, 'Xiaomi', 'Smart Band 9', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (43, 4, 'DJI', 'Osmo Action 4', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (44, 4, 'DJI', 'Osmo Pocket 3', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (45, 4, 'GoPro', 'Hero 12 Black', NULL, NULL, NULL, 1, 'platform', 1, NULL, '2026-06-03 19:09:30', '2026-06-03 19:09:30');
INSERT INTO `product_spu` VALUES (46, 1, '荣耀', '200pro', 3400.00, '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-05/96190df6-fe72-42eb-a587-96c74bfdfc78.jpg\"]', NULL, 1, 'merchant', 1, NULL, '2026-06-05 09:43:22', '2026-06-08 18:45:43');
INSERT INTO `product_spu` VALUES (47, 1, '荣耀', '500pro', 4000.00, '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/388102d7-4d4c-452a-b9e7-789347b42d13.jpg\"]', NULL, 0, 'merchant', 2, NULL, '2026-06-08 16:47:34', '2026-06-08 18:45:40');
INSERT INTO `product_spu` VALUES (48, 1, 'Apple', 'iPhone17pro', 10000.00, '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/c151027b-89c5-49c0-a1e9-eee046512b77.jpg\"]', NULL, 1, 'merchant', 1, NULL, '2026-06-08 18:49:14', '2026-06-08 18:56:21');
INSERT INTO `product_spu` VALUES (49, 1, '小米', '15', 4000.00, '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/1f72ccf1-adb5-4b05-a805-07d3292df84b.jpg\"]', NULL, 0, 'merchant', 2, NULL, '2026-06-08 20:28:11', '2026-06-08 20:28:38');
INSERT INTO `product_spu` VALUES (50, 1, '小米', '15pro', 4200.00, '[\"https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/2f92fcac-99ec-4fa0-bbf4-837969e42403.bmp\"]', NULL, 1, 'merchant', 1, 9, '2026-06-08 21:06:44', '2026-06-09 14:02:35');

-- ----------------------------
-- Table structure for punishment_records
-- ----------------------------
DROP TABLE IF EXISTS `punishment_records`;
CREATE TABLE `punishment_records`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `target_type` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'user / merchant / merchant_phone / conversation',
  `target_id` bigint NOT NULL,
  `punishment_level` tinyint NOT NULL COMMENT '1=警告 2=封禁 3=永久封禁',
  `reason` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `operator_id` bigint NOT NULL,
  `related_phone_id` bigint NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_target`(`target_type` ASC, `target_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 3 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '处罚记录表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of punishment_records
-- ----------------------------
INSERT INTO `punishment_records` VALUES (1, 'merchant_phone', 50, 1, '下架你', 1, 50, '2026-06-05 09:45:47');
INSERT INTO `punishment_records` VALUES (2, 'merchant_phone', 52, 1, '1', 1, 52, '2026-06-05 10:44:29');

-- ----------------------------
-- Table structure for shopping_cart
-- ----------------------------
DROP TABLE IF EXISTS `shopping_cart`;
CREATE TABLE `shopping_cart`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `listing_id` bigint NOT NULL COMMENT '商品ID(关联merchant_offer.id)',
  `quantity` int NOT NULL DEFAULT 1 COMMENT '商品数量',
  `selected` tinyint(1) NOT NULL DEFAULT 1 COMMENT '是否选中',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_listing`(`user_id` ASC, `listing_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_listing_id`(`listing_id` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 15 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '购物车表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of shopping_cart
-- ----------------------------

-- ----------------------------
-- Table structure for shops
-- ----------------------------
DROP TABLE IF EXISTS `shops`;
CREATE TABLE `shops`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '商家用户ID',
  `shop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '店铺名称',
  `logo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺Logo URL',
  `contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系人姓名',
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系电话',
  `license_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '营业执照图片URL',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '店铺简介',
  `open_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '营业开始时间',
  `close_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '营业结束时间',
  `address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '店铺地址',
  `audit_status` tinyint NOT NULL DEFAULT 2 COMMENT '审核状态：1=待审核 2=已通过 3=已拒绝',
  `reject_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '拒绝原因',
  `reviewed_by` bigint NULL DEFAULT NULL COMMENT '审核人ID',
  `reviewed_at` timestamp NULL DEFAULT NULL COMMENT '审核时间',
  `pending_shop_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核店铺名称',
  `pending_logo` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核店铺Logo',
  `pending_contact_name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核联系人姓名',
  `pending_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核联系电话',
  `pending_license_image` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核营业执照图片',
  `pending_description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '待审核店铺简介',
  `pending_open_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核营业开始时间',
  `pending_address` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核店铺地址',
  `pending_close_time` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '待审核营业结束时间',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_shops_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_shops_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of shops
-- ----------------------------
INSERT INTO `shops` VALUES (2, 8, '商家', NULL, NULL, '', NULL, NULL, NULL, NULL, NULL, 2, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '2026-06-04 21:16:16', '2026-06-04 21:16:16');
INSERT INTO `shops` VALUES (3, 9, 'qianlangzi数码产品', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/shop/2026-06-09/56d8234b-997b-4506-9b51-2485189ca3f4.jpg', '千浪子', '17331917528', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/merchant/2026-06-08/a79114ea-5086-4e43-9921-998ef552983e.bmp', '太和三楼', '09:00', '18:00', '太和三楼', 2, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, '2026-06-08 16:16:25', '2026-06-09 15:25:35');

-- ----------------------------
-- Table structure for sms_codes
-- ----------------------------
DROP TABLE IF EXISTS `sms_codes`;
CREATE TABLE `sms_codes`  (
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '手机号',
  `code` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '验证码',
  `expire_at` timestamp NOT NULL COMMENT '过期时间',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`phone`) USING BTREE,
  INDEX `idx_expire`(`expire_at` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of sms_codes
-- ----------------------------

-- ----------------------------
-- Table structure for user_favorites
-- ----------------------------
DROP TABLE IF EXISTS `user_favorites`;
CREATE TABLE `user_favorites`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `phone_id` bigint NOT NULL COMMENT '关联merchant_offer.id',
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_phone_favorite`(`user_id` ASC, `phone_id` ASC) USING BTREE,
  INDEX `fk_favorites_offer`(`phone_id` ASC) USING BTREE,
  CONSTRAINT `fk_favorites_offer` FOREIGN KEY (`phone_id`) REFERENCES `merchant_offer` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_favorites_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 38 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_favorites
-- ----------------------------
INSERT INTO `user_favorites` VALUES (27, 8, 16, '2026-06-02 17:12:29');
INSERT INTO `user_favorites` VALUES (28, 8, 45, '2026-06-03 14:49:53');
INSERT INTO `user_favorites` VALUES (29, 8, 44, '2026-06-03 14:49:58');
INSERT INTO `user_favorites` VALUES (30, 8, 18, '2026-06-03 14:50:55');
INSERT INTO `user_favorites` VALUES (31, 8, 53, '2026-06-05 19:48:21');
INSERT INTO `user_favorites` VALUES (32, 8, 11, '2026-06-05 19:51:47');
INSERT INTO `user_favorites` VALUES (33, 8, 51, '2026-06-05 20:08:32');
INSERT INTO `user_favorites` VALUES (35, 8, 48, '2026-06-05 20:29:06');
INSERT INTO `user_favorites` VALUES (36, 8, 49, '2026-06-05 20:39:52');
INSERT INTO `user_favorites` VALUES (37, 8, 55, '2026-06-08 19:12:58');

-- ----------------------------
-- Table structure for user_history
-- ----------------------------
DROP TABLE IF EXISTS `user_history`;
CREATE TABLE `user_history`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `phone_id` bigint NOT NULL COMMENT '关联merchant_offer.id',
  `viewed_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_phone_history`(`user_id` ASC, `phone_id` ASC) USING BTREE,
  INDEX `fk_history_offer`(`phone_id` ASC) USING BTREE,
  CONSTRAINT `fk_history_offer` FOREIGN KEY (`phone_id`) REFERENCES `merchant_offer` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_history_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 52 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of user_history
-- ----------------------------
INSERT INTO `user_history` VALUES (14, 8, 16, '2026-06-05 20:28:24');
INSERT INTO `user_history` VALUES (15, 8, 27, '2026-06-02 17:14:45');
INSERT INTO `user_history` VALUES (16, 8, 44, '2026-06-05 20:10:24');
INSERT INTO `user_history` VALUES (17, 8, 45, '2026-06-05 11:09:55');
INSERT INTO `user_history` VALUES (18, 8, 18, '2026-06-03 14:50:51');
INSERT INTO `user_history` VALUES (19, 8, 8, '2026-06-03 14:52:09');
INSERT INTO `user_history` VALUES (20, 8, 11, '2026-06-05 19:51:36');
INSERT INTO `user_history` VALUES (21, 8, 4, '2026-06-04 15:54:59');
INSERT INTO `user_history` VALUES (22, 8, 5, '2026-06-04 16:07:40');
INSERT INTO `user_history` VALUES (23, 8, 2, '2026-06-04 16:12:48');
INSERT INTO `user_history` VALUES (24, 8, 53, '2026-06-09 15:48:24');
INSERT INTO `user_history` VALUES (25, 8, 43, '2026-06-05 19:50:14');
INSERT INTO `user_history` VALUES (26, 8, 51, '2026-06-05 20:39:58');
INSERT INTO `user_history` VALUES (27, 8, 48, '2026-06-05 20:39:45');
INSERT INTO `user_history` VALUES (28, 8, 49, '2026-06-05 20:39:49');
INSERT INTO `user_history` VALUES (29, 8, 17, '2026-06-05 20:28:32');
INSERT INTO `user_history` VALUES (43, 8, 54, '2026-06-09 14:15:20');
INSERT INTO `user_history` VALUES (45, 8, 55, '2026-06-09 15:48:00');
INSERT INTO `user_history` VALUES (51, 8, 26, '2026-06-09 15:55:31');

-- ----------------------------
-- Table structure for user_login_identities
-- ----------------------------
DROP TABLE IF EXISTS `user_login_identities`;
CREATE TABLE `user_login_identities`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
  `user_id` bigint NOT NULL COMMENT 'users.id',
  `identity_type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'phone / wechat_openid / wechat_unionid',
  `appid` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT '' COMMENT 'Mini program appid, empty for global credentials like phone',
  `identifier` varchar(191) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT 'Credential identifier',
  `verified` tinyint NOT NULL DEFAULT 1 COMMENT '0=unverified 1=verified',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '0=disabled 1=active',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `last_login_at` datetime NULL DEFAULT NULL,
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_login_identity`(`identity_type` ASC, `appid` ASC, `identifier` ASC) USING BTREE,
  INDEX `idx_login_identity_user`(`user_id` ASC) USING BTREE,
  CONSTRAINT `fk_login_identity_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE = InnoDB AUTO_INCREMENT = 22 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'User login credentials bound to users.id' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of user_login_identities
-- ----------------------------
INSERT INTO `user_login_identities` VALUES (7, 9, 'phone', '', 'wx_1j9dWg', 1, 1, '2026-06-07 21:14:22', '2026-06-07 21:14:22', NULL);
INSERT INTO `user_login_identities` VALUES (13, 8, 'wechat_openid', '', 'oi6xT3YznFTY2uayqYtOWpO0yUlE', 1, 1, '2026-06-02 15:41:35', '2026-06-09 16:39:05', '2026-06-09 16:39:05');
INSERT INTO `user_login_identities` VALUES (14, 9, 'wechat_openid', '', 'oR9NJ3eZEZGGA-NuhMfFXR1j9dWg', 1, 1, '2026-06-07 21:14:22', '2026-06-10 13:08:57', '2026-06-10 13:08:57');

-- ----------------------------
-- Table structure for users
-- ----------------------------
DROP TABLE IF EXISTS `users`;
CREATE TABLE `users`  (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `openid` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `unionid` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `nickname` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
  `avatar` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `bio` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `role` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL DEFAULT 'user' COMMENT '用户角色: user(普通买家), merchant(商家)',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '用户状态: 1=正常, 0=禁用',
  `disable_reason` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '账号禁用原因',
  `password` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '密码（BCrypt加密）',
  `default_contact_phone` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '默认联系电话',
  `default_contact_wechat` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '默认联系微信',
  `is_watermark_enabled` tinyint NOT NULL DEFAULT 0 COMMENT '实拍图自动加水印 0=关闭 1=开启',
  `is_notification_enabled` tinyint NOT NULL DEFAULT 1 COMMENT '新消息通知 0=关闭 1=开启',
  `is_deleted` tinyint NOT NULL DEFAULT 0 COMMENT '逻辑删除 0=正常 1=已删除',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_openid`(`openid` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 10 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- Records of users
-- ----------------------------
INSERT INTO `users` VALUES (8, 'oi6xT3YznFTY2uayqYtOWpO0yUlE', NULL, '😅', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/avatar/2026-06-09/7184f708-64f9-46e6-9db4-38390cb08888.jpeg', '17333191752', '', '2026-06-02 15:41:35', '2026-06-09 16:39:07', 'merchant', 1, NULL, 'jZae727K08KaOmKSgOaGzww/XVqGr/PKEgIMkjrcbJI=', '', NULL, 0, 1, 0);
INSERT INTO `users` VALUES (9, 'oR9NJ3eZEZGGA-NuhMfFXR1j9dWg', NULL, '😅', 'https://displayphone-1254057461.cos.ap-beijing.myqcloud.com/avatar/2026-06-10/1cf93dc4-7314-4db5-a535-7c74c1a65828.jpeg', 'wx_1j9dWg', NULL, '2026-06-07 21:14:22', '2026-06-10 13:08:58', 'merchant', 1, NULL, NULL, '17331917528', NULL, 0, 1, 0);

SET FOREIGN_KEY_CHECKS = 1;
