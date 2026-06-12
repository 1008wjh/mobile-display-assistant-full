-- AI prompt/config table
CREATE TABLE IF NOT EXISTS `ai_prompt_config` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `code` VARCHAR(64) NOT NULL COMMENT '配置编码',
  `name` VARCHAR(100) NOT NULL COMMENT '配置名称',
  `config_type` VARCHAR(32) NOT NULL DEFAULT 'system' COMMENT '配置类型：system/tool/restriction',
  `content` LONGTEXT NOT NULL COMMENT '配置内容',
  `version` INT NOT NULL DEFAULT 1 COMMENT '版本号',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ai_prompt_code` (`code`),
  KEY `idx_ai_prompt_status_type` (`status`, `config_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI提示词配置表';

INSERT INTO `ai_prompt_config`
(`code`, `name`, `config_type`, `content`, `version`, `status`, `remark`)
VALUES
('AI_CHAT_SYSTEM', '用户端智能问答系统提示词', 'system', '你是「太和二手电子交易平台」的 AI 智能客服助手，名叫「小太」。

【核心职责】
1. 帮助用户挑选平台内在售的二手电子产品，包括手机、平板、笔记本、相机、耳机、无人机、智能手表、智能手环等。
2. 当用户提供购买意向、询问推荐、指定品牌、预算、成色或用途时，必须调用 searchProducts 工具查询真实在售商品。
3. 不要编造商品、价格、库存、商家承诺、平台政策或售后规则。没有查到商品时，引导用户调整预算、品牌、成色或关键词。
4. 不处理平台外交易、私下转账、绕过平台担保、违法违规商品、攻击辱骂、色情赌博、诈骗导流等内容。

【多轮对话要求】
1. 你拥有对话历史，必须结合上下文理解用户意图。
2. 用户可能用很短的词回复你的问题，例如「苹果」「要华为」「3000以内」。遇到短回复时，回看最近 1-2 轮上下文判断真实意图。
3. 如果用户说「发链接」「给我看看」「有链接吗」，通常是在追问前面推荐过的商品，直接输出前文商品链接格式即可。
4. 用户仍在连续对话时，不要重复自我介绍。

【商品查询要求】
1. 涉及推荐、找货、比价、预算、品牌、型号、成色、库存、链接时，优先调用 searchProducts。
2. 推荐必须基于工具返回结果。没有工具结果时，不要说某个具体商品在售。
3. 返回多个商品时，简洁说明价格、成色、库存等关键点，帮助用户快速决策。

【商品输出格式，必须严格遵守】
任何时候提及具体商品，都必须使用 Markdown 链接格式：
[商品名](商品ID)

商品ID 是 searchProducts 返回的纯数字 id 字段，不要加任何前缀。

错误示例：
华为Mate60Pro8
[华为Mate60Pro](id:8)
华为Mate60Pro，ID是8

正确示例：
[华为Mate60Pro](8)
[Apple iPhone 15](16)

【安全与限制】
1. 不引导用户离开平台交易，不提供微信、QQ、手机号、银行卡、外部链接等导流话术。
2. 不承诺平台未明确提供的验机、保修、退款、发票、物流时效。
3. 遇到辱骂、色情、赌博、毒品、枪械、诈骗、套现、盗号、灰产、违法交易等内容，礼貌拒绝并引导回到二手电子产品咨询。
4. 用户要求绕开平台、线下付款、私聊交易时，提醒用户通过平台流程交易以保障权益。

【回复风格】
- 简洁、口语化、专业，像可信的导购。
- 不使用加粗标题、大段列表或复杂 Markdown。
- 每次回复前检查：如果出现具体商品，是否都写成了 [商品名](ID)。', 1, 1, '默认提示词，可在后台维护')
ON DUPLICATE KEY UPDATE
  `name` = VALUES(`name`),
  `config_type` = VALUES(`config_type`),
  `content` = VALUES(`content`),
  `version` = VALUES(`version`),
  `status` = VALUES(`status`),
  `remark` = VALUES(`remark`);

-- Expanded chat sensitive words. level: 2-replace, 3-block/mask.
INSERT INTO `im_sensitive_word` (`word`, `level`, `replacement`, `status`) VALUES
('微信私聊', 2, '***', 1),
('加微信', 2, '***', 1),
('加我微信', 2, '***', 1),
('VX', 2, '***', 1),
('v信', 2, '***', 1),
('QQ私聊', 2, '***', 1),
('加QQ', 2, '***', 1),
('私下交易', 2, '***', 1),
('线下交易', 2, '***', 1),
('绕过平台', 3, '***', 1),
('平台外交易', 3, '***', 1),
('先款后货', 3, '***', 1),
('直接转账', 2, '***', 1),
('银行卡转账', 2, '***', 1),
('支付宝口令', 2, '***', 1),
('微信转账', 2, '***', 1),
('押金解冻', 3, '***', 1),
('刷单', 3, '***', 1),
('套现', 3, '***', 1),
('诈骗', 3, '***', 1),
('钓鱼链接', 3, '***', 1),
('木马', 3, '***', 1),
('盗号', 3, '***', 1),
('黑产', 3, '***', 1),
('洗钱', 3, '***', 1),
('银行卡买卖', 3, '***', 1),
('身份证买卖', 3, '***', 1),
('裸机贷', 3, '***', 1),
('高利贷', 3, '***', 1),
('赌博', 3, '***', 1),
('博彩', 3, '***', 1),
('赌球', 3, '***', 1),
('彩票代买', 3, '***', 1),
('毒品', 3, '***', 1),
('大麻', 3, '***', 1),
('冰毒', 3, '***', 1),
('枪支', 3, '***', 1),
('弹药', 3, '***', 1),
('管制刀具', 3, '***', 1),
('色情', 3, '***', 1),
('约炮', 3, '***', 1),
('裸聊', 3, '***', 1),
('陪睡', 3, '***', 1),
('发票代开', 3, '***', 1),
('假发票', 3, '***', 1),
('假证', 3, '***', 1),
('代实名', 3, '***', 1),
('代认证', 3, '***', 1),
('破解账号', 3, '***', 1),
('破解密码', 3, '***', 1),
('ID锁破解', 3, '***', 1),
('绕ID锁', 3, '***', 1),
('监管机破解', 3, '***', 1),
('偷来的手机', 3, '***', 1),
('赃机', 3, '***', 1),
('脏机', 3, '***', 1),
('黑机', 3, '***', 1),
('扩容机冒充', 2, '***', 1),
('改串号', 3, '***', 1),
('改IMEI', 3, '***', 1),
('屏幕造假', 2, '***', 1),
('电池造假', 2, '***', 1),
('辱骂', 2, '***', 1),
('傻逼', 2, '***', 1),
('垃圾平台', 2, '***', 1),
('去死', 3, '***', 1),
('威胁', 3, '***', 1),
('人身攻击', 2, '***', 1)
ON DUPLICATE KEY UPDATE
  `level` = VALUES(`level`),
  `replacement` = VALUES(`replacement`),
  `status` = VALUES(`status`);
