-- 官方指导价使用 merchant_offer.original_price 存储，不再作为类目动态属性渲染。
DELETE FROM category_attribute
WHERE attr_key = 'original_price';

UPDATE merchant_offer
SET dynamic_attributes = JSON_REMOVE(dynamic_attributes, '$.original_price')
WHERE dynamic_attributes IS NOT NULL
  AND JSON_VALID(dynamic_attributes)
  AND JSON_CONTAINS_PATH(dynamic_attributes, 'one', '$.original_price');
