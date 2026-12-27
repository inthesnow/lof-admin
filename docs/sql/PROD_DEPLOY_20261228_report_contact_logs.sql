-- ============================================================================
-- 리포트 — 대면 및 TM 상담 기록 (MAK 검수 p19·p20, 2026-12-28)
--
-- 트레이너가 앱 리포트의 상담 후보 명단에서 남기는 상담 기록. 관리자는 리포트의
-- '업무 보고'와 상담 관리(/consults) 목록에서 열람만 한다.
--   - 원천 테이블은 건드리지 않는다(report_ 접두어 신규 테이블 하나만 추가).
--   - 상담 이력은 전부 보존한다. 재연락 명단은 회원별 "가장 최근 기록"만 본다.
--   - 결과 '거절'은 후보 명단에서 숨기지 않고 표시만 한다(결정 D5).
--
--   - 같은 저장 요청이 두 번 와도(네트워크 재시도 등) 한 건만 남는다 — 화면이 만든
--     request_key를 지점 안에서 유일하게 둔다(uq_rcl_request). NULL은 제약 대상이 아니다.
--
-- 순수 추가(CREATE TABLE IF NOT EXISTS + 조건부 컬럼 추가)라 재실행 안전하다. 기존 데이터 변경 없음.
-- 적용 순서: 이 SQL 먼저 → lof-admin jar 교체(새 코드가 이 테이블을 읽는다).
-- ============================================================================

CREATE TABLE IF NOT EXISTS report_contact_logs (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    gym_id            BIGINT       NOT NULL,
    member_id         VARCHAR(50)  NOT NULL COMMENT 'users.user_id',
    trainer_id        VARCHAR(50)  NOT NULL COMMENT '기록한 담당 트레이너 users.user_id',
    method            ENUM('FACE','TM') NOT NULL COMMENT '대면 / TM(전화)',
    result            ENUM('PROGRESS','RECALL','ABSENT','REJECTED') NOT NULL
                      COMMENT '상담 진행 / 재연락 요청 / 부재(TM만) / 거절',
    progress          TEXT         NULL COMMENT '상세 내용',
    remark            TEXT         NULL COMMENT '특이사항',
    contact_date      DATE         NOT NULL COMMENT '상담일',
    next_contact_date DATE         NULL COMMENT '다음 연락일(상담일 이후, 거절이면 NULL)',
    created_by_crm_id VARCHAR(36)  NULL COMMENT '저장한 세션의 crm_users.id(감사용)',
    request_key       VARCHAR(64)  NULL COMMENT '화면이 만든 저장 요청 키 — 같은 키는 한 번만 저장',
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_rcl_member (gym_id, member_id, contact_date),
    KEY idx_rcl_trainer (gym_id, trainer_id, contact_date),
    KEY idx_rcl_next (gym_id, next_contact_date),
    UNIQUE KEY uq_rcl_request (gym_id, request_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 위 CREATE가 생기기 전에 테이블을 먼저 만든 환경(로컬 2026-12-28 오전분)을 위한 보강.
-- 이미 컬럼·인덱스가 있으면 아무것도 하지 않는다.
SET @c := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'report_contact_logs'
              AND COLUMN_NAME = 'request_key');
SET @q := IF(@c = 0,
    'ALTER TABLE report_contact_logs ADD COLUMN request_key VARCHAR(64) NULL COMMENT ''화면이 만든 저장 요청 키 — 같은 키는 한 번만 저장'' AFTER created_by_crm_id',
    'SELECT 1');
PREPARE st FROM @q; EXECUTE st; DEALLOCATE PREPARE st;

SET @i := (SELECT COUNT(*) FROM information_schema.STATISTICS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'report_contact_logs'
              AND INDEX_NAME = 'uq_rcl_request');
SET @q := IF(@i = 0,
    'ALTER TABLE report_contact_logs ADD UNIQUE KEY uq_rcl_request (gym_id, request_key)',
    'SELECT 1');
PREPARE st FROM @q; EXECUTE st; DEALLOCATE PREPARE st;
