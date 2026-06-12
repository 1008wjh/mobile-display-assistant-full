-- V7: 更新外键引用到 merchant_phone_item，删除旧表
-- 前置条件：V6 已将 merchant_phones 数据迁移到 merchant_phone_item

-- ============================================================
-- Step 1: 构建 old_id → new_id 映射表
-- 通过 seller_id + price + created_at 精确匹配
-- ============================================================
DROP TABLE IF EXISTS `_tmp_phone_id_map`;
CREATE TEMPORARY TABLE `_tmp_phone_id_map` (
    `old_id` BIGINT NOT NULL,
    `new_id` BIGINT NOT NULL,
    PRIMARY KEY (`old_id`)
);

INSERT INTO `_tmp_phone_id_map` (`old_id`, `new_id`)
SELECT mp.id, mpi.id
FROM `merchant_phones` mp
JOIN `merchant_phone_item` mpi
    ON mpi.seller_id = mp.seller_id
   AND mpi.price = mp.price
   AND mpi.created_at = mp.created_at
WHERE mp.is_deleted = 0;

-- ============================================================
-- Step 2: 更新 orders.merchant_phone_id
-- ============================================================
UPDATE `orders` o
JOIN `_tmp_phone_id_map` m ON o.merchant_phone_id = m.old_id
SET o.merchant_phone_id = m.new_id;

-- 更新外键约束：指向 merchant_phone_item
ALTER TABLE `orders`
    DROP FOREIGN KEY IF EXISTS `fk_orders_phone`,
    DROP INDEX IF EXISTS `fk_orders_phone`;

ALTER TABLE `orders`
    ADD INDEX `fk_orders_phone`(`merchant_phone_id`),
    ADD CONSTRAINT `fk_orders_phone`
        FOREIGN KEY (`merchant_phone_id`) REFERENCES `merchant_phone_item` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- ============================================================
-- Step 3: 更新 user_favorites.phone_id
-- ============================================================
UPDATE `user_favorites` uf
JOIN `_tmp_phone_id_map` m ON uf.phone_id = m.old_id
SET uf.phone_id = m.new_id;

-- 更新外键约束
ALTER TABLE `user_favorites`
    DROP FOREIGN KEY IF EXISTS `fk_favorites_phone`,
    DROP INDEX IF EXISTS `fk_favorites_phone`;

ALTER TABLE `user_favorites`
    ADD INDEX `fk_favorites_phone`(`phone_id`),
    ADD CONSTRAINT `fk_favorites_phone`
        FOREIGN KEY (`phone_id`) REFERENCES `merchant_phone_item` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- ============================================================
-- Step 4: 更新 user_history.phone_id
-- ============================================================
UPDATE `user_history` uh
JOIN `_tmp_phone_id_map` m ON uh.phone_id = m.old_id
SET uh.phone_id = m.new_id;

-- 更新外键约束
ALTER TABLE `user_history`
    DROP FOREIGN KEY IF EXISTS `fk_history_phone`,
    DROP INDEX IF EXISTS `fk_history_phone`;

ALTER TABLE `user_history`
    ADD INDEX `fk_history_phone`(`phone_id`),
    ADD CONSTRAINT `fk_history_phone`
        FOREIGN KEY (`phone_id`) REFERENCES `merchant_phone_item` (`id`)
        ON DELETE RESTRICT ON UPDATE RESTRICT;

-- ============================================================
-- Step 5: 清理临时表
-- ============================================================
DROP TEMPORARY TABLE IF EXISTS `_tmp_phone_id_map`;

-- ============================================================
-- Step 6: 删除 after_sales 表（及其外键）
-- ============================================================
ALTER TABLE `after_sales`
    DROP FOREIGN KEY IF EXISTS `fk_as_buyer`,
    DROP FOREIGN KEY IF EXISTS `fk_as_order`,
    DROP FOREIGN KEY IF EXISTS `fk_as_seller`;

DROP TABLE IF EXISTS `after_sales`;

-- ============================================================
-- Step 7: 删除 merchant_phones 旧表（及其外键）
-- ============================================================
ALTER TABLE `merchant_phones`
    DROP FOREIGN KEY IF EXISTS `fk_mp_phone`,
    DROP FOREIGN KEY IF EXISTS `fk_mp_seller`;

DROP TABLE IF EXISTS `merchant_phones`;
