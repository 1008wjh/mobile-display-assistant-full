-- V6: 将旧表 merchant_phones 数据迁移到新表 merchant_phone_item
-- 通过 brand+model 匹配 SPU，通过 spu_id+color+ram+rom+network_type 匹配 SKU

-- Step 1: 把旧表中出现但 phone_spu 里没有的品牌+型号插入 SPU
INSERT IGNORE INTO `phone_spu` (`brand`, `model`, `status`)
SELECT DISTINCT
    COALESCE(NULLIF(mp.brand, ''), '未知'),
    COALESCE(NULLIF(mp.model, ''), '未知'),
    1
FROM `merchant_phones` mp
WHERE mp.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM `phone_spu` s
      WHERE s.brand = COALESCE(NULLIF(mp.brand, ''), '未知')
        AND s.model = COALESCE(NULLIF(mp.model, ''), '未知')
  );

-- Step 2: 把旧表中出现但 phone_sku_template 里没有的规格插入 SKU 模板
INSERT IGNORE INTO `phone_sku_template` (`spu_id`, `color`, `ram`, `rom`, `network_type`, `status`)
SELECT DISTINCT
    s.id,
    COALESCE(NULLIF(mp.color, ''), '默认'),
    COALESCE(NULLIF(mp.ram, ''), '-'),
    COALESCE(NULLIF(mp.rom, ''), '-'),
    COALESCE(NULLIF(mp.network_type, ''), '全网通'),
    1
FROM `merchant_phones` mp
JOIN `phone_spu` s
    ON s.brand = COALESCE(NULLIF(mp.brand, ''), '未知')
   AND s.model = COALESCE(NULLIF(mp.model, ''), '未知')
WHERE mp.is_deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM `phone_sku_template` k
      WHERE k.spu_id = s.id
        AND k.color = COALESCE(NULLIF(mp.color, ''), '默认')
        AND k.ram = COALESCE(NULLIF(mp.ram, ''), '-')
        AND k.rom = COALESCE(NULLIF(mp.rom, ''), '-')
        AND k.network_type = COALESCE(NULLIF(mp.network_type, ''), '全网通')
  );

-- Step 3: 迁移数据到 merchant_phone_item
INSERT INTO `merchant_phone_item` (
    `sku_id`, `seller_id`, `price`, `original_price`,
    `condition_level`, `condition_desc`, `battery_health`, `repair_history`,
    `screen_condition`, `body_condition`, `images`, `accessories`,
    `contact_phone`, `contact_wechat`, `description`, `warranty_status`,
    `tags`, `views`, `collections`, `status`, `reject_reason`,
    `submit_count`, `is_deleted`, `created_at`, `updated_at`
)
SELECT
    k.id,
    mp.seller_id,
    mp.price,
    mp.original_price,
    mp.condition_level,
    mp.condition_desc,
    mp.battery_health,
    mp.repair_history,
    mp.screen_condition,
    mp.body_condition,
    mp.images,
    mp.accessories,
    mp.contact_phone,
    mp.contact_wechat,
    mp.description,
    mp.warranty_status,
    mp.tags,
    mp.views,
    mp.collections,
    mp.status,
    mp.reject_reason,
    mp.submit_count,
    mp.is_deleted,
    mp.created_at,
    mp.updated_at
FROM `merchant_phones` mp
JOIN `phone_spu` s
    ON s.brand = COALESCE(NULLIF(mp.brand, ''), '未知')
   AND s.model = COALESCE(NULLIF(mp.model, ''), '未知')
JOIN `phone_sku_template` k
    ON k.spu_id = s.id
   AND k.color = COALESCE(NULLIF(mp.color, ''), '默认')
   AND k.ram = COALESCE(NULLIF(mp.ram, ''), '-')
   AND k.rom = COALESCE(NULLIF(mp.rom, ''), '-')
   AND k.network_type = COALESCE(NULLIF(mp.network_type, ''), '全网通')
WHERE mp.is_deleted = 0;
