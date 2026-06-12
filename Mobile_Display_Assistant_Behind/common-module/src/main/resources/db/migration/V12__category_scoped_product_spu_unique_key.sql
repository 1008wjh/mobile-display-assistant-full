-- V12: Product SPU is unique within a category, not globally.
-- Merchants submit brand/model as product master data; admin governs offers and can
-- later merge/disable duplicate SPUs if needed.

ALTER TABLE `product_spu`
    DROP INDEX `uk_brand_model`;

ALTER TABLE `product_spu`
    ADD UNIQUE KEY `uk_category_brand_model` (`category_id`, `brand`, `model`);
