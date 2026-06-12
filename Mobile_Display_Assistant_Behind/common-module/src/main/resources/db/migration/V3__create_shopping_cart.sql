CREATE TABLE `shopping_cart` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `listing_id` BIGINT NOT NULL COMMENT '商品ID（listings表）',
  `quantity` INT NOT NULL DEFAULT 1 COMMENT '商品数量',
  `selected` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否选中：0-未选中，1-选中',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_listing` (`user_id`, `listing_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_listing_id` (`listing_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车表';
