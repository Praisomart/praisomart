-- Praisomart product code migration for the production H2 database.
-- The production profile sets Hibernate's default schema to PAISOMART_AUTH.
-- Run once against the existing production database before deploying the backend JAR.

ALTER TABLE IF EXISTS PAISOMART_AUTH.PRODUCTS
    ADD COLUMN IF NOT EXISTS PRODUCT_CODE VARCHAR(64);

-- Existing products receive a stable code based on their existing database ID.
UPDATE PAISOMART_AUTH.PRODUCTS
SET PRODUCT_CODE = CONCAT('PM-', CAST(ID AS VARCHAR))
WHERE PRODUCT_CODE IS NULL OR TRIM(PRODUCT_CODE) = '';

CREATE UNIQUE INDEX IF NOT EXISTS UX_PRODUCTS_PRODUCT_CODE
    ON PAISOMART_AUTH.PRODUCTS(PRODUCT_CODE);
