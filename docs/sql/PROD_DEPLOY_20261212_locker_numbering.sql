-- 라커 구역 — 번호 자동부여 방향 설정 추가 (2026-12-12)
--
-- 배경: 구역 생성 시 라커 번호를 1..total_count로 순차 부여하는데, 그 순서가
--       "가로로 한 줄을 채우고 다음 줄, 왼쪽부터"로 고정돼 있었다. 현장 라커는
--       세로로 채번하거나 오른쪽부터 시작하는 경우가 있어 실물과 어긋났다.
--
-- numbering_axis      ROW = 한 행을 끝까지 채우고 다음 행 (가로)
--                     COL = 한 열을 위에서 아래로 채우고 다음 열 (세로)
-- numbering_direction LEFT  = 왼쪽에서 시작해 오른쪽으로 진행
--                     RIGHT = 오른쪽에서 시작해 왼쪽으로 진행
--
--   ROW/LEFT    ROW/RIGHT   COL/LEFT    COL/RIGHT
--   1 2 3       3 2 1       1 3 5       5 3 1
--   4 5 6       6 5 4       2 4 6       6 4 2
--
-- 성격: 순수 추가. 기본값이 현재 동작(ROW/LEFT)이라 기존 구역은 번호도 화면 배치도
--       전혀 바뀌지 않는다. 재실행해도 안전하다.
--
-- 주의: 이 값은 **구역 생성 시점에만** 쓰인다. 이미 만들어진 구역의 방향을 바꾸면
--       번호와 실물 라커의 대응이 깨지므로 수정 경로를 제공하지 않는다.

SET @c1 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'locker_zone'
              AND COLUMN_NAME = 'numbering_axis');
SET @d1 := IF(@c1 = 0,
    'ALTER TABLE locker_zone
        ADD COLUMN numbering_axis ENUM(''ROW'',''COL'') NOT NULL DEFAULT ''ROW''
            COMMENT ''번호 채번 축: ROW=가로(행 우선), COL=세로(열 우선)'' AFTER cols_count',
    'SELECT ''numbering_axis 이미 존재 — 건너뜀'' AS note');
PREPARE s1 FROM @d1; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @c2 := (SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'locker_zone'
              AND COLUMN_NAME = 'numbering_direction');
SET @d2 := IF(@c2 = 0,
    'ALTER TABLE locker_zone
        ADD COLUMN numbering_direction ENUM(''LEFT'',''RIGHT'') NOT NULL DEFAULT ''LEFT''
            COMMENT ''번호 진행 방향: LEFT=왼쪽부터, RIGHT=오른쪽부터'' AFTER numbering_axis',
    'SELECT ''numbering_direction 이미 존재 — 건너뜀'' AS note');
PREPARE s2 FROM @d2; EXECUTE s2; DEALLOCATE PREPARE s2;

SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'locker_zone'
  AND COLUMN_NAME IN ('numbering_axis','numbering_direction');
