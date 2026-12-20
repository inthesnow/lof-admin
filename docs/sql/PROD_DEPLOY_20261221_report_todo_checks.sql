-- 트레이너 TODO 완료 체크 저장소 (2026-12-21)
--
-- 리포트의 TODO 목록은 매번 계산해서 보여주는 것이고 실제로 "생성"하지 않는다.
-- 체크 표시만 이 테이블에 남긴다 — 원천 테이블은 건드리지 않으며, 지시서대로
-- report_ 접두사 전용 테이블이다.
--
-- item_key: 계산된 항목을 날짜가 바뀌어도 같은 항목으로 알아보게 하는 키.
--   tpl:<report_todo_templates.id>  매일 반복 항목
--   auto:lessons / auto:expiring / auto:pt-soon / auto:unassigned  계산 항목
-- trainer_id: users.user_id(varchar). 트레이너가 없는 지점 공통 행은 '__GYM__'.
-- todo_date: 리포트의 기준일. 같은 항목이라도 날짜마다 따로 체크된다.
--
-- 재실행 안전(IF NOT EXISTS). 운영 적용은 검수 후 사람이 실행할 것.

CREATE TABLE IF NOT EXISTS report_todo_checks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    gym_id BIGINT NOT NULL,
    trainer_id VARCHAR(50) NOT NULL,
    todo_date DATE NOT NULL,
    item_key VARCHAR(100) NOT NULL,
    done TINYINT(1) NOT NULL DEFAULT 0,
    checked_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_report_todo_checks (gym_id, trainer_id, todo_date, item_key),
    KEY idx_report_todo_checks_lookup (gym_id, todo_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
