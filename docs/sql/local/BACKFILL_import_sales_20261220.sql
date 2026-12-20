-- 엑셀 일괄등록으로 들어온 이용권의 누락 매출 백필 (2026-12-20)
--
-- ⚠️ 지금은 **로컬 개발 DB 전용**이다. 운영에는 적용하지 않는다(사용자 지시, 2026-12-20).
--    로컬에서 개발을 마무리한 뒤 운영 반영 여부를 따로 결정한다.
--    그래서 docs/sql/local/ 아래에 둔다 — 상위 폴더의 "남아있으면 운영 미적용" 규칙 대상 아님.
--
-- 배경:
--   매출 기록은 MyBatisMemberService의 recordSale 한 곳에서만 일어났는데, 엑셀 일괄등록
--   (MyBatisMemberImportService)은 memberMapper.insertMembership()만 직접 호출하고 그 경로를
--   타지 않았다. 그래서 이관된 이용권은 membership에만 남고 sale/crm_sales/settlement_ledger
--   어디에도 안 들어가 매출 화면이 0원으로 보였다.
--   짐투투(gym_id=3): 이용권 131건 45,747,000원 vs sale 0건.
--   코드 쪽은 SaleRecorder 컴포넌트 분리 + import 3개 지점에서 호출하도록 수정했고(같은 날),
--   이 스크립트는 **그 수정 이전에 이미 들어온 과거 데이터**를 메운다.
--
-- 날짜 기준:
--   매출 인식일 = membership.start_date(실제 구매일). 이관 실행일(created_at, 2026-08-26)이
--   아니다. start_date를 써야 월별 매출이 실제 구매 시점대로 분포한다.
--
-- 대상:
--   paid_amount > 0 인 행만. 엑셀 템플릿에는 결제금액 컬럼이 회원권/PT 행에만 있고
--   락커·운동복에는 아예 없어서 그쪽은 전부 0원이다 — 0원 행을 만들면 매출 내역에
--   "0원에 팔았다"는 유령 행만 쌓이고 합계는 어차피 그대로다.
--
-- 상품명:
--   membership 테이블에는 product_name 컬럼 자체가 없다 — 엑셀의 '상품명'(G열)은 등록
--   시점에 Membership 객체에만 담겼다가 버려졌고 DB에 남지 않았다. 그래서 백필은 유형
--   라벨(이용권/PT/락커/운동복/GX)만 쓴다. 원래 상품명이 필요하면 원본 엑셀이 있어야 한다.
--
-- 메모를 복사하지 않는 이유:
--   membership.memo에 회원 주소가 들어 있는 행이 있다(운동복 35건 — 엑셀 메모(U열)에
--   주소를 적어 보낸 것으로 보임). 그대로 sale.memo / crm_sales.note로 옮기면 매출 화면과
--   CSV 내보내기로 개인정보가 번진다. 그래서 고정 표식 문구만 넣는다.
--
-- 멱등성:
--   (gym_id, user_id, type, start_date, paid_amount) 조합으로 기존 매출 유무를 판정한다.
--   대상 데이터에 이 조합의 중복이 0건인 것을 확인하고 선택했다.
--   settlement_ledger는 (channel, external_transaction_id) 유니크 제약이 2차 방어선이다.

SET @gym_id := 3;   -- 짐투투 헬스&PT (TT22)

-- 적용 전 현황
SELECT '적용 전' AS 구분,
       (SELECT COUNT(*) FROM membership WHERE gym_id=@gym_id)                AS 이용권,
       (SELECT COUNT(*) FROM sale WHERE gym_id=@gym_id)                      AS sale,
       (SELECT COUNT(*) FROM crm_sales WHERE gym_id=@gym_id)                 AS crm_sales,
       (SELECT COUNT(*) FROM settlement_ledger WHERE gym_id=@gym_id)         AS 정산원장;

-- ── 1) sale ────────────────────────────────────────────────────────────────
-- 상품명이 비어있으면 개별 등록과 같은 한글 라벨을 쓴다(MyBatisMemberService.INDIVIDUAL_TYPE_LABEL).
INSERT INTO sale (user_id, product_name, product_type, amount, payment_method, sale_date, memo, gym_id)
SELECT ms.user_id,
       CASE ms.type WHEN 'MEMBERSHIP' THEN '이용권' WHEN 'PT' THEN 'PT'
                    WHEN 'LOCKER' THEN '락커'   WHEN 'ITEM' THEN '운동복'
                    WHEN 'GROUP' THEN 'GX'     ELSE ms.type END,
       ms.type,
       ms.paid_amount,
       COALESCE(NULLIF(ms.payment_method, ''), '미지정'),
       ms.start_date,
       '타사 CRM 이관 등록 (매출 백필 2026-12-20)',
       ms.gym_id
  FROM membership ms
 WHERE ms.gym_id = @gym_id
   AND ms.paid_amount > 0
   AND NOT EXISTS (
         SELECT 1 FROM sale s
          WHERE s.gym_id = ms.gym_id AND s.user_id = ms.user_id
            AND s.product_type = ms.type AND s.sale_date = ms.start_date
            AND s.amount = ms.paid_amount);

-- ── 2) crm_sales ───────────────────────────────────────────────────────────
-- sales_type ENUM은 membership/pt/feedback_ticket만 허용 → PT 외 전부 membership.
INSERT INTO crm_sales (id, gym_id, member_id, sales_type, reg_type, amount, payment_method, sale_date, note, created_at)
SELECT UUID(), ms.gym_id, ms.user_id,
       IF(ms.type = 'PT', 'pt', 'membership'),
       CASE ms.reg_type WHEN 'NEW' THEN 'new' WHEN 'RE' THEN 're'
                        WHEN 'RE_INFLOW' THEN 're_inflow' WHEN 'SINGLE_ITEM' THEN 'single_item'
                        ELSE NULL END,
       ms.paid_amount,
       ms.payment_method,
       ms.start_date,
       CONCAT(CASE ms.type WHEN 'MEMBERSHIP' THEN '이용권' WHEN 'PT' THEN 'PT'
                           WHEN 'LOCKER' THEN '락커'   WHEN 'ITEM' THEN '운동복'
                           WHEN 'GROUP' THEN 'GX'     ELSE ms.type END,
              ' · 타사 CRM 이관 등록 (매출 백필 2026-12-20)'),
       NOW()
  FROM membership ms
 WHERE ms.gym_id = @gym_id
   AND ms.paid_amount > 0
   AND NOT EXISTS (
         SELECT 1 FROM crm_sales c
          WHERE c.gym_id = ms.gym_id AND c.member_id = ms.user_id
            AND c.sale_date = ms.start_date AND c.amount = ms.paid_amount
            AND c.sales_type = IF(ms.type = 'PT', 'pt', 'membership'));

-- ── 3) settlement_ledger ───────────────────────────────────────────────────
-- 카운터 채널은 외부 결제 거래ID가 없어 sale.id를 대신 쓴다(insertCounterSale과 동일 규칙).
-- 라이브 경로는 occurred_at/recognized_at에 NOW()를 넣지만, 과거 거래 백필이므로 실제
-- 구매일을 넣어야 채널별 월 매출이 맞는다. source_table/source_id로 백필분을 식별할 수 있다.
INSERT INTO settlement_ledger
      (gym_id, member_id, channel, product_id, product_type, gross_amount, net_amount,
       external_transaction_id, status, occurred_at, recognized_at, source_table, source_id)
SELECT s.gym_id, s.user_id, 'COUNTER', s.product_type, s.product_type, s.amount, s.amount,
       CONCAT('COUNTER-', s.id), 'PAID',
       TIMESTAMP(s.sale_date), TIMESTAMP(s.sale_date), 'sale', s.id
  FROM sale s
 WHERE s.gym_id = @gym_id
   AND s.amount > 0
   AND NOT EXISTS (
         SELECT 1 FROM settlement_ledger l
          WHERE l.channel = 'COUNTER'
            AND l.external_transaction_id = CONCAT('COUNTER-', s.id));

-- 적용 후 현황
SELECT '적용 후' AS 구분,
       (SELECT COUNT(*) FROM membership WHERE gym_id=@gym_id)        AS 이용권,
       (SELECT COUNT(*) FROM sale WHERE gym_id=@gym_id)              AS sale,
       (SELECT COUNT(*) FROM crm_sales WHERE gym_id=@gym_id)         AS crm_sales,
       (SELECT COUNT(*) FROM settlement_ledger WHERE gym_id=@gym_id) AS 정산원장;

SELECT '합계 대조' AS 구분,
       FORMAT((SELECT IFNULL(SUM(paid_amount),0) FROM membership WHERE gym_id=@gym_id),0) AS 이용권_실결제,
       FORMAT((SELECT IFNULL(SUM(amount),0) FROM sale WHERE gym_id=@gym_id),0)            AS sale_합계,
       FORMAT((SELECT IFNULL(SUM(amount),0) FROM crm_sales WHERE gym_id=@gym_id),0)       AS crm_합계,
       FORMAT((SELECT IFNULL(SUM(gross_amount),0) FROM settlement_ledger WHERE gym_id=@gym_id),0) AS 원장_합계;

SELECT DATE_FORMAT(sale_date,'%Y-%m') AS 월, COUNT(*) AS 건수, FORMAT(SUM(amount),0) AS 금액
  FROM sale WHERE gym_id=@gym_id GROUP BY 월 ORDER BY 월;
