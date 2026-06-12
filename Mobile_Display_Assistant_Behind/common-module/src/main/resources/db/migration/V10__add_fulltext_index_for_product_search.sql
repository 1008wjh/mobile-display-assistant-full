-- 添加商品搜索关键词的全文索引，提升AI商品搜索性能
-- MySQL 全文索引可以高效处理LIKE模糊查询

-- 为 merchant_phone_item 表的 description 字段添加全文索引
ALTER TABLE merchant_offer
ADD FULLTEXT INDEX idx_description_fulltext (description);

-- 为 phone_spu 表的 brand 和 model 字段添加全文索引（如果还没有）
ALTER TABLE product_spu
ADD FULLTEXT INDEX idx_brand_model_fulltext (brand, model);
