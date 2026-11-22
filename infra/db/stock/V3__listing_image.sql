-- 종목 대표 이미지 경로 (docs/design/F001-core-trading-loop.md §5.5).
-- 그림 파일은 콘솔이 정적 파일로 내보낸다 (frontend/src/jsMain/resources/listings/<SYMBOL>.webp, ADR-0008).
-- 여기에는 경로만 둔다. 이미지가 없는 종목은 NULL 이고 콘솔은 이름 첫 글자를 보여 준다.

ALTER TABLE listing
    ADD COLUMN image_path VARCHAR(200),
    ADD CONSTRAINT chk_listing_image_path CHECK (image_path IS NULL OR image_path ~ '^/listings/[A-Z0-9]{2,8}\.webp$');

UPDATE listing
SET image_path = '/listings/' || symbol || '.webp'
WHERE symbol IN ('WHAL', 'DLPN', 'STAR', 'GLOW', 'CTTN', 'GLXY', 'MOON', 'RAIN', 'BOLT', 'DKBI');
