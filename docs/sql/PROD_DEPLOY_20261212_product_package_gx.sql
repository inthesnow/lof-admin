-- 상품 패키지 — GX(그룹수업) 구성요소 추가 (2026-12-12)
--
-- 배경: 상품은 이용권/PT/락커/운동복 4종 조합으로만 구성할 수 있었다. GX 수업 자체는
--       class_session/class_attendee로 이미 운영 중인데 "수업권을 파는" 경로가 없었다.
--
-- 단위: 기간제(개월 + 일) — 락커/운동복과 동일한 방식. 횟수제가 아니다.
--       membership.type = 'GROUP' 으로 기록된다(varchar(30)라 DDL 변경 불필요,
--       화면 라벨 맵에도 GROUP='그룹수업'이 이미 있었음).
--
-- 성격: 순수 추가. gx_enabled 기본값 0이라 기존 상품은 전혀 영향받지 않는다.
--       재실행해도 안전하다.

SET @c1 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_package'
              AND COLUMN_NAME = 'gx_enabled');
SET @d1 := IF(@c1 = 0,
    'ALTER TABLE product_package
        ADD COLUMN gx_enabled TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''GX(그룹수업) 포함 여부''',
    'SELECT ''gx_enabled 이미 존재 — 건너뜀'' AS note');
PREPARE s1 FROM @d1; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @c2 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_package'
              AND COLUMN_NAME = 'gx_duration_months');
SET @d2 := IF(@c2 = 0,
    'ALTER TABLE product_package
        ADD COLUMN gx_duration_months INT NULL COMMENT ''GX 이용 기간(개월)''',
    'SELECT ''gx_duration_months 이미 존재 — 건너뜀'' AS note');
PREPARE s2 FROM @d2; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @c3 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_package'
              AND COLUMN_NAME = 'gx_duration_days');
SET @d3 := IF(@c3 = 0,
    'ALTER TABLE product_package
        ADD COLUMN gx_duration_days INT NULL COMMENT ''GX 이용 기간(일)''',
    'SELECT ''gx_duration_days 이미 존재 — 건너뜀'' AS note');
PREPARE s3 FROM @d3; EXECUTE s3; DEALLOCATE PREPARE s3;

SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'product_package'
  AND COLUMN_NAME LIKE 'gx_%'
ORDER BY ORDINAL_POSITION;
