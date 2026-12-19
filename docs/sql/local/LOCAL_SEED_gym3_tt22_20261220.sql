-- =============================================================================
-- [로컬 전용] 짐투투 헬스&PT (gym_id=3, 지점코드 TT22) 테스트 데이터 시드
-- 작성 2026-12-20
-- =============================================================================
-- 목적
--   운영 DB 사본(linkfit_prod_check, 2026-10-22 덤프)에 있는 TT22 지점 데이터를
--   로컬 개발 DB(linkfit)로 복사한다. 이렇게 하면 "엑셀 일괄등록으로 들어온
--   회원권 131건(₩45,747,000)에 sale/crm_sales/settlement_ledger 기록이 하나도
--   없는" 상태를 로컬에서 그대로 재현해, 매출 화면/집계/정산 경로를 테스트할 수 있다.
--
-- ⚠️ 운영 DB에서 절대 실행하지 말 것 — DELETE/INSERT를 수행한다.
--    대상은 gym_id=3 과 그 지점 소속 회원(user_gym.gym_id=3)으로만 한정되며,
--    기존 로컬 지점(gym_id=1 LF01, gym_id=101 LF02) 데이터는 건드리지 않는다.
--
-- 전제
--   같은 MariaDB 인스턴스에 linkfit_prod_check 스키마가 복원되어 있어야 한다.
--   (없으면 운영 덤프를 그 이름으로 먼저 복원할 것)
--
-- 재실행 안전
--   매 실행마다 gym 3 데이터를 전부 지우고 다시 넣는다. 테스트로 만든 매출/회원권도
--   함께 초기화되므로, 테스트를 망친 뒤 "처음 상태"로 되돌리는 용도로도 쓸 수 있다.
--
-- 로그인
--   지점코드 TT22 / 아이디 admin / 비밀번호 = 이 로컬 DB의 LF01 admin 계정과 동일.
--   (운영 비밀번호 해시를 가져오지 않고, 로컬 admin 계정의 해시를 그대로 복사한다.
--    이 스크립트 어디에도 평문 비밀번호를 쓰지 않는다.)
-- =============================================================================

USE linkfit;

SET @SRC = 'linkfit_prod_check';   -- 참고용 메모. 아래 쿼리는 스키마명을 직접 쓴다.

-- -----------------------------------------------------------------------------
-- 0-1) 사전 점검 — 복사 대상 테이블의 컬럼 구성/순서가 두 스키마에서 같은지 확인
--      결과가 0건이어야 아래 'SELECT *' 복사가 안전하다. 행이 나오면 그 테이블의
--      INSERT 를 product_package 처럼 컬럼 명시 방식으로 바꿔야 한다.
--      (users / product_package 는 이미 명시 방식이라 점검 대상에서 뺀다)
-- -----------------------------------------------------------------------------
SELECT t.table_name AS `컬럼구성이_어긋난_테이블`
  FROM (SELECT 'gym' table_name UNION ALL SELECT 'gym_setting' UNION ALL SELECT 'user_profiles'
        UNION ALL SELECT 'user_auth' UNION ALL SELECT 'user_gym' UNION ALL SELECT 'user_gym_request_log'
        UNION ALL SELECT 'user_subscriptions' UNION ALL SELECT 'membership' UNION ALL SELECT 'member_tickets'
        UNION ALL SELECT 'ticket_logs' UNION ALL SELECT 'trainer_members' UNION ALL SELECT 'attendance'
        UNION ALL SELECT 'crm_users' UNION ALL SELECT 'crm_re_registration' UNION ALL SELECT 'crm_daily_stats'
        UNION ALL SELECT 'settlement_batch') t
 WHERE (SELECT GROUP_CONCAT(column_name ORDER BY ordinal_position) FROM information_schema.columns
         WHERE table_schema = 'linkfit_prod_check' AND table_name = t.table_name)
    <> (SELECT GROUP_CONCAT(column_name ORDER BY ordinal_position) FROM information_schema.columns
         WHERE table_schema = 'linkfit'            AND table_name = t.table_name);

-- -----------------------------------------------------------------------------
-- 0) 기존에 심어둔 gym 3 회원 식별 (최초 실행 시엔 0건)
-- -----------------------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS tmp_g3_old;
CREATE TEMPORARY TABLE tmp_g3_old (user_id VARCHAR(50) PRIMARY KEY);
INSERT INTO tmp_g3_old (user_id) SELECT user_id FROM user_gym WHERE gym_id = 3;

-- -----------------------------------------------------------------------------
-- 1) 초기화 — 자식 테이블부터 역순으로 삭제
-- -----------------------------------------------------------------------------
DELETE FROM settlement_ledger      WHERE gym_id = 3;   -- 테스트로 생긴 매출 원장
DELETE FROM crm_sales              WHERE gym_id = 3;   -- 테스트로 생긴 CRM 매출
DELETE FROM sale                   WHERE gym_id = 3;   -- 테스트로 생긴 매출
DELETE FROM membership             WHERE gym_id = 3;
DELETE FROM member_tickets         WHERE gym_id = 3;
DELETE FROM attendance             WHERE gym_id = 3;
DELETE FROM crm_re_registration    WHERE gym_id = 3;
DELETE FROM crm_daily_stats        WHERE gym_id = 3;
DELETE FROM settlement_batch       WHERE gym_id = 3;
DELETE FROM user_gym_request_log   WHERE gym_id = 3;
DELETE FROM crm_users              WHERE gym_id = 3;
DELETE FROM product_package        WHERE gym_id = 3;
DELETE FROM gym_setting            WHERE gym_id = 3;

DELETE FROM ticket_logs        WHERE user_id   IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM trainer_members    WHERE member_id IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM trainer_members    WHERE trainer_id IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM user_subscriptions WHERE user_id   IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM user_auth          WHERE user_id   IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM user_profiles      WHERE user_id   IN (SELECT user_id FROM tmp_g3_old);

DELETE FROM user_gym WHERE gym_id = 3;
DELETE FROM users    WHERE user_id IN (SELECT user_id FROM tmp_g3_old);
DELETE FROM gym      WHERE id = 3;

-- -----------------------------------------------------------------------------
-- 2) 복사할 회원 집합 (운영 사본 기준)
-- -----------------------------------------------------------------------------
DROP TEMPORARY TABLE IF EXISTS tmp_g3;
CREATE TEMPORARY TABLE tmp_g3 (user_id VARCHAR(50) PRIMARY KEY);
INSERT INTO tmp_g3 (user_id)
SELECT user_id FROM linkfit_prod_check.user_gym WHERE gym_id = 3;

-- -----------------------------------------------------------------------------
-- 3) 지점 → 회원 → 소속/상세 → 이용권 순으로 삽입
-- -----------------------------------------------------------------------------

-- 3-1) 지점
INSERT INTO gym SELECT * FROM linkfit_prod_check.gym WHERE id = 3;

-- 3-2) 회원 계정
--   users.grade 컬럼은 운영 사본에만 있고 로컬엔 없어(코드도 쓰지 않음) 컬럼을 명시한다.
INSERT INTO users (`id`,`email`,`created_at`,`updated_at`,`is_active`,`role`,`user_id`,`nickname`,`deleted_at`)
SELECT u.`id`,u.`email`,u.`created_at`,u.`updated_at`,u.`is_active`,u.`role`,u.`user_id`,u.`nickname`,u.`deleted_at`
  FROM linkfit_prod_check.users u
 WHERE u.user_id IN (SELECT user_id FROM tmp_g3);

-- 3-3) 회원 상세 / 앱 로그인 / 구독
INSERT INTO user_profiles      SELECT * FROM linkfit_prod_check.user_profiles      WHERE user_id IN (SELECT user_id FROM tmp_g3);
INSERT INTO user_auth          SELECT * FROM linkfit_prod_check.user_auth          WHERE user_id IN (SELECT user_id FROM tmp_g3);
INSERT INTO user_subscriptions SELECT * FROM linkfit_prod_check.user_subscriptions WHERE user_id IN (SELECT user_id FROM tmp_g3);

-- 3-4) 지점 소속 / 가입 신청 이력
INSERT INTO user_gym             SELECT * FROM linkfit_prod_check.user_gym             WHERE gym_id = 3;
INSERT INTO user_gym_request_log SELECT * FROM linkfit_prod_check.user_gym_request_log WHERE gym_id = 3;

-- 3-5) 담당 트레이너 / 티켓
INSERT INTO trainer_members SELECT * FROM linkfit_prod_check.trainer_members WHERE member_id IN (SELECT user_id FROM tmp_g3);
INSERT INTO member_tickets  SELECT * FROM linkfit_prod_check.member_tickets  WHERE gym_id = 3;
INSERT INTO ticket_logs     SELECT * FROM linkfit_prod_check.ticket_logs     WHERE user_id IN (SELECT user_id FROM tmp_g3);

-- 3-6) 지점 설정 / 상품 패키지
INSERT INTO gym_setting     SELECT * FROM linkfit_prod_check.gym_setting     WHERE gym_id = 3;
-- product_package 는 로컬/운영 사본의 컬럼 '순서'가 달라(SELECT * 로 넣으면 값이 어긋난다)
-- 컬럼을 명시한다. 아래 0-1) 점검 쿼리가 다른 테이블을 집어내면 그 테이블도 같은 방식으로 바꿀 것.
INSERT INTO product_package
       (`id`,`gym_id`,`name`,`price`,`description`,`is_active`,`created_at`,
        `membership_enabled`,`membership_duration_months`,`membership_duration_days`,
        `pt_enabled`,`pt_session_count`,
        `locker_enabled`,`locker_duration_months`,`locker_duration_days`,
        `uniform_enabled`,`uniform_duration_months`,`uniform_duration_days`)
SELECT p.`id`,p.`gym_id`,p.`name`,p.`price`,p.`description`,p.`is_active`,p.`created_at`,
       p.`membership_enabled`,p.`membership_duration_months`,p.`membership_duration_days`,
       p.`pt_enabled`,p.`pt_session_count`,
       p.`locker_enabled`,p.`locker_duration_months`,p.`locker_duration_days`,
       p.`uniform_enabled`,p.`uniform_duration_months`,p.`uniform_duration_days`
  FROM linkfit_prod_check.product_package p WHERE p.gym_id = 3;

-- 3-7) 이용권(회원권/PT/운동복) — 이게 이번 검증의 핵심 데이터
--   운영 사본 기준 131건 / ₩45,747,000, 전부 2026-08-26 하루에 등록됨(엑셀 일괄등록 흔적).
--   대응하는 sale/crm_sales/settlement_ledger 행은 운영에도 0건이므로 여기서도 복사하지 않는다
--   — "매출이 비어 있는 상태"를 그대로 재현하는 것이 목적.
INSERT INTO membership SELECT * FROM linkfit_prod_check.membership WHERE gym_id = 3;

-- 3-8) 출석 / 재등록 / 일별통계 / 정산배치
INSERT INTO attendance         SELECT * FROM linkfit_prod_check.attendance         WHERE gym_id = 3;
INSERT INTO crm_re_registration SELECT * FROM linkfit_prod_check.crm_re_registration WHERE gym_id = 3;
INSERT INTO crm_daily_stats    SELECT * FROM linkfit_prod_check.crm_daily_stats    WHERE gym_id = 3;
INSERT INTO settlement_batch   SELECT * FROM linkfit_prod_check.settlement_batch   WHERE gym_id = 3;

-- -----------------------------------------------------------------------------
-- 4) CRM 로그인 계정
-- -----------------------------------------------------------------------------
INSERT INTO crm_users SELECT * FROM linkfit_prod_check.crm_users WHERE gym_id = 3;

-- 운영 비밀번호 해시로는 로컬에서 로그인할 수 없으므로, 이 로컬 DB의 LF01 admin 계정
-- 해시를 그대로 복사한다 → TT22/admin 의 비밀번호 = LF01/admin 의 비밀번호.
-- 2차 비밀번호와 잠금 카테고리도 LF01 admin 과 동일하게 맞춰 잠금에 막히지 않게 한다.
SET @pw  := (SELECT password_hash        FROM crm_users WHERE gym_id = 1 AND username = 'admin' LIMIT 1);
SET @pw2 := (SELECT second_password_hash FROM crm_users WHERE gym_id = 1 AND username = 'admin' LIMIT 1);

UPDATE crm_users
   SET password_hash        = @pw,
       second_password_hash = @pw2,
       must_change_password = 0,
       locked_categories    = NULL
 WHERE gym_id = 3
   AND role = 'gym_admin'
   AND @pw IS NOT NULL;   -- LF01 admin 이 없으면 아무것도 바꾸지 않는다

-- 트레이너 계정(gymtwo2@naver.com)은 app_user_id 위임 검증이라 앱 비밀번호를 그대로 쓴다
-- (user_auth 를 함께 복사했으므로 운영과 동일한 앱 비밀번호로 로그인 가능).

DROP TEMPORARY TABLE IF EXISTS tmp_g3_old;
DROP TEMPORARY TABLE IF EXISTS tmp_g3;

-- -----------------------------------------------------------------------------
-- 5) 검증 — 기대값은 아래 주석 참고
-- -----------------------------------------------------------------------------
SELECT '지점'       AS 항목, CONCAT(name, ' / ', branch_code) AS 값 FROM gym WHERE id = 3;

SELECT 'user_gym'           AS 테이블, COUNT(*) AS 건수, NULL AS 금액 FROM user_gym           WHERE gym_id = 3
UNION ALL SELECT 'users',           COUNT(*), NULL FROM users u JOIN user_gym g ON g.user_id = u.user_id AND g.gym_id = 3
UNION ALL SELECT 'membership',      COUNT(*), SUM(paid_amount) FROM membership WHERE gym_id = 3
UNION ALL SELECT 'member_tickets',  COUNT(*), NULL FROM member_tickets WHERE gym_id = 3
UNION ALL SELECT 'sale',            COUNT(*), SUM(amount) FROM sale WHERE gym_id = 3
UNION ALL SELECT 'crm_sales',       COUNT(*), SUM(amount) FROM crm_sales WHERE gym_id = 3
UNION ALL SELECT 'settlement_ledger', COUNT(*), SUM(gross_amount) FROM settlement_ledger WHERE gym_id = 3;
-- 기대값: user_gym 298 / users 298 / membership 131건 45,747,000원 / member_tickets 293
--         sale 0 / crm_sales 0 / settlement_ledger 0  ← 이 0이 바로 재현하려는 문제 상태

SELECT COUNT(*) AS 매출없는_회원권_건수, SUM(ms.paid_amount) AS 집계안되는_금액
  FROM membership ms
 WHERE ms.gym_id = 3
   AND NOT EXISTS (SELECT 1 FROM sale s
                    WHERE s.gym_id = ms.gym_id AND s.user_id = ms.user_id
                      AND DATE(s.sale_date) = DATE(ms.start_date));
-- 기대값: 131건 / 45,747,000원 (전부)
