-- 为 product_spu 表添加商家提交人ID字段，与商家端 PhoneSpu.createdBy 对应。
-- 幂等执行：仅当列不存在时才添加，避免 Duplicate column 错误。
SET @column_exists = (
  SELECT COUNT(*) FROM information_schema.columns
  WHERE table_schema = DATABASE() AND table_name = 'product_spu' AND column_name = 'created_by'
);
SET @sql = IF(@column_exists = 0,
  'ALTER TABLE product_spu ADD COLUMN created_by BIGINT NULL COMMENT ''商家提交人ID(source=merchant时记录)'' AFTER verification_status',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
