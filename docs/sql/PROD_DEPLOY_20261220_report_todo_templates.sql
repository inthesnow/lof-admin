-- 리포팅 에이전트 — 매일 반복 TODO 항목 (2026-12-20)
--
-- 배경: 리포팅 미리보기의 TODO는 지금까지 전부 데이터에서 계산한 항목(만료 대상 연락,
--       PT 소진 임박 연락 등)뿐이었다. 지점이 자기 운영 규칙으로 정한 "매일 하는 일"
--       (예: 오픈 점검, 전일 미출석 회원 연락)을 넣을 자리가 없었다.
--
-- 이 테이블: 지점이 직접 적는 TODO 항목의 "원본"이다. enabled=1인 항목만 매일 모든
--       트레이너의 TODO 목록에 자동으로 들어간다. 날짜별 생성/완료 상태는 저장하지
--       않는다 — TODO 목록은 조회 시점에 계산되므로 켜 두면 매일 그대로 나온다.
--       (날짜별 행과 완료 체크를 남기려면 개발 지시서의 report_* 영속화 배치가 필요하다.)
--
-- 개발 지시서 규칙: 신규 테이블은 report_ 접두어 전용이고, 기존 공유 테이블(users,
--       membership, trainer_* 등)은 건드리지 않는다. 이 파일은 그 범위를 지킨다.
--
-- 적용 범위: 로컬(linkfit)에만 적용했다. 운영 미적용 — docs/sql/에 파일이 남아 있는 것이
--       곧 "운영 미적용"이라는 이 저장소의 관례다(docs/sql/README.md).
--
-- 재실행 안전(idempotent).

CREATE TABLE IF NOT EXISTS report_todo_templates (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    gym_id     BIGINT       NOT NULL                   COMMENT '지점 — 항상 로그인 계정의 소속으로 기록',
    title      VARCHAR(200) NOT NULL                   COMMENT '관리자가 입력한 할 일 문구',
    enabled    TINYINT(1)   NOT NULL DEFAULT 1         COMMENT '1이면 매일 TODO 목록에 자동 포함',
    sort_order INT          NOT NULL DEFAULT 0         COMMENT '표시 순서 — 추가 순',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_report_todo_templates_gym (gym_id, enabled, sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='리포팅 에이전트 — 지점이 정한 매일 반복 TODO 항목';

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_COMMENT
  FROM information_schema.COLUMNS
 WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'report_todo_templates'
 ORDER BY ORDINAL_POSITION;
