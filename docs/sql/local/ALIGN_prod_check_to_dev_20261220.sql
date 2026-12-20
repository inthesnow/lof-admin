-- 운영 덤프 사본(linkfit_prod_check)을 현재 운영 + 개발(linkfit) 스키마에 맞춤 (2026-12-20)
--
-- ⚠️ 실행 대상은 로컬 스크래치 스키마 `linkfit_prod_check` 하나뿐이다.
--    실제 운영 DB에서 실행하지 말 것. (운영엔 이미 전부 반영돼 있어 무의미하다.)
--    이 파일이 docs/sql/local/ 아래 있는 이유 = 상위 폴더의 "남아있으면 운영 미적용"
--    규칙의 적용 대상이 아니라는 뜻. 운영 배포 대상 파일이 아니다.
--
-- 배경:
--   `linkfit_prod_check`는 2026-10-22 운영 덤프다. 그 이후 운영에 실제로 배포된
--   마이그레이션이 이 사본엔 빠져 있어서, information_schema로 로컬과 대조하면
--   "운영에 없는 컬럼"이 7개나 뜬다 — 전부 거짓 양성이다. 그 잡음 때문에 진짜
--   미적용 항목(아래 B)이 묻힌다.
--
-- A) 운영엔 이미 있는데 이 사본에만 없던 것 — 아래에서 DDL만 재생한다.
--      crm_sales.payment_method                 (2026-11-10 운영 배포 완료)
--      product.duration_days / session_count    (2026-11-10 운영 배포 완료)
--      exercises.sort_body/sort_type/sort_body_type (2026-11-16 이전 배포 완료)
--      body_records.steps                       (2026-11-18 배포 완료)
--      ticket_logs.ticket_type ENUM + 'PT'      (2026-11-16 이전 배포 완료)
--    ※ sort_columns 원본 마이그레이션엔 운동 수백 건의 정렬값 UPDATE가 함께 들어
--      있었으나 여기선 **의도적으로 제외**했다. 목적이 스키마 정렬이고, 데이터
--      백필을 사본에 맹목적으로 재생하면 덤프의 실제 운영 데이터를 덮어쓴다.
--
-- B) 진짜로 운영 미적용인 것 — 이 파일이 아니라 각자의 파일로 적용한다.
--      docs/sql/PROD_DEPLOY_20261212_locker_numbering.sql
--      docs/sql/PROD_DEPLOY_20261212_product_package_gx.sql
--    (2026-12-20에 이 사본에 적용해 검증 완료. 운영 적용은 사람 승인 후 별도로.)
--
-- 성격: 전부 순수 추가(additive). 재실행해도 안전하다.

-- ── A-1. crm_sales.payment_method ───────────────────────────────────────────
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='crm_sales'
                 AND COLUMN_NAME='payment_method')=0,
  'ALTER TABLE crm_sales ADD COLUMN payment_method VARCHAR(50) NULL AFTER amount',
  'SELECT ''crm_sales.payment_method 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- ── A-2. product.duration_days ──────────────────────────────────────────────
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='product'
                 AND COLUMN_NAME='duration_days')=0,
  'ALTER TABLE product ADD COLUMN duration_days INT NOT NULL DEFAULT 0 AFTER price',
  'SELECT ''product.duration_days 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- ── A-3. product.session_count ──────────────────────────────────────────────
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='product'
                 AND COLUMN_NAME='session_count')=0,
  'ALTER TABLE product ADD COLUMN session_count INT NULL AFTER duration_days',
  'SELECT ''product.session_count 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- ── A-4. body_records.steps ─────────────────────────────────────────────────
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='body_records'
                 AND COLUMN_NAME='steps')=0,
  'ALTER TABLE body_records ADD COLUMN steps INT NULL COMMENT ''회원이 직접 입력한 걸음 수'' AFTER note',
  'SELECT ''body_records.steps 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- ── A-5. exercises.sort_body / sort_type / sort_body_type (컬럼만, 값 백필 없음) ──
SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='exercises'
                 AND COLUMN_NAME='sort_body')=0,
  'ALTER TABLE exercises ADD COLUMN sort_body SMALLINT UNSIGNED NULL COMMENT ''부위 필터 노출순번'' AFTER sort_order',
  'SELECT ''exercises.sort_body 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='exercises'
                 AND COLUMN_NAME='sort_type')=0,
  'ALTER TABLE exercises ADD COLUMN sort_type SMALLINT UNSIGNED NULL COMMENT ''유형 필터 노출순번'' AFTER sort_body',
  'SELECT ''exercises.sort_type 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

SET @s := IF((SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='exercises'
                 AND COLUMN_NAME='sort_body_type')=0,
  'ALTER TABLE exercises ADD COLUMN sort_body_type SMALLINT UNSIGNED NULL COMMENT ''부위+유형 필터 노출순번'' AFTER sort_type',
  'SELECT ''exercises.sort_body_type 이미 존재 — 건너뜀'' AS note');
PREPARE p FROM @s; EXECUTE p; DEALLOCATE PREPARE p;

-- ── A-6. ticket_logs.ticket_type ENUM에 'PT' 추가 (동일 타입 재실행은 무해) ──
ALTER TABLE ticket_logs
  MODIFY ticket_type ENUM('ONE_POINT','FEEDBACK','FREE_FEEDBACK','PHOTO','VIDEO','PT') NOT NULL;

-- ── 확인: 로컬(linkfit)에 있는데 이 사본에 없는 컬럼이 남았는가 ──────────────
SELECT l.TABLE_NAME, l.COLUMN_NAME, l.COLUMN_TYPE
  FROM information_schema.COLUMNS l
  JOIN information_schema.TABLES t
    ON t.TABLE_SCHEMA=DATABASE() AND t.TABLE_NAME=l.TABLE_NAME AND t.TABLE_TYPE='BASE TABLE'
 WHERE l.TABLE_SCHEMA='linkfit'
   AND NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS p
                    WHERE p.TABLE_SCHEMA=DATABASE() AND p.TABLE_NAME=l.TABLE_NAME
                      AND p.COLUMN_NAME=l.COLUMN_NAME)
 ORDER BY 1,2;
-- 기대 결과: onepoint_requests.note 한 건만 남는다.
--   이 컬럼은 로컬에만 있는 죽은 잔재이며 매퍼는 운영에도 있는 `notes`를 쓴다.
--   운영에 추가할 이유가 없고, 로컬에서 지우는 건 DROP이라 별도 승인 대상이다.
