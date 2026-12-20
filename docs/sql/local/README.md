# docs/sql/local — 로컬 개발 DB 전용 스크립트

> ⚠️ **이 디렉토리의 파일은 운영 DB에서 실행하지 않습니다.**
> 상위 `docs/sql/`의 "여기 남아 있는 파일 = 아직 운영 미적용" 규칙은 이 디렉토리에
> 적용되지 않습니다. 여기 있는 건 **운영 반영 대상이 아니라 로컬 재현/테스트용 시드**입니다.

## 파일

| 파일 | 내용 |
|---|---|
| `LOCAL_SEED_gym3_tt22_20261220.sql` | 짐투투 헬스&PT(gym_id=3, TT22) 지점 데이터를 운영 사본(`linkfit_prod_check`)에서 로컬 `linkfit`으로 복사. 회원 298명 / 이용권 131건(₩45,747,000) / 매출 0건 상태를 그대로 재현한다. |

## 실행

```bash
mysql -u linkfit -p linkfit < docs/sql/local/LOCAL_SEED_gym3_tt22_20261220.sql
```

- 같은 인스턴스에 운영 덤프가 `linkfit_prod_check` 스키마로 복원되어 있어야 합니다.
- 재실행하면 gym 3 데이터(테스트로 만든 매출·이용권 포함)를 전부 지우고 다시 넣습니다 —
  테스트를 망친 뒤 초기 상태로 되돌리는 용도로도 씁니다.
- 로그인: 지점코드 `TT22` / 아이디 `admin` / 비밀번호는 **이 로컬 DB의 LF01 `admin`과 동일**
  (스크립트가 LF01 admin의 해시를 복사합니다 — 평문 비밀번호는 어디에도 쓰지 않습니다).

## 왜 필요한가

엑셀 회원 일괄등록(`MyBatisMemberImportService`)은 `membership` 행만 만들고
`recordSale()`을 타지 않기 때문에 `sale` / `crm_sales` / `settlement_ledger`에
아무 기록도 남기지 않습니다. 짐투투 지점이 정확히 그 상태(회원권 131건, 매출 0원)라,
이 시드를 넣으면 **매출 화면이 ₩0으로 뜨는 문제를 로컬에서 그대로 재현**하고
보정 로직을 안전하게 검증할 수 있습니다.

## 주의

- `SELECT *` 복사는 두 스키마의 컬럼 구성·순서가 같다는 전제에 의존합니다. 스크립트 앞부분의
  점검 쿼리가 어긋난 테이블을 출력하면, 그 테이블의 INSERT를 `product_package`처럼
  컬럼 명시 방식으로 바꿔야 합니다.
- `users.grade`는 운영 사본에만 있고 로컬/코드에는 없어 복사 대상에서 제외합니다.

---

## 스키마 정렬 스크립트 (2026-12-20 추가)

운영 덤프 사본과 로컬 개발 DB의 스키마가 양방향으로 어긋나 있어, `information_schema`
전수 대조로 정리한 결과물이다. 둘 다 재실행 안전하고 **운영 DB 대상이 아니다**.

| 파일 | 대상 스키마 | 내용 |
|---|---|---|
| `ALIGN_prod_check_to_dev_20261220.sql` | `linkfit_prod_check` | 덤프(10-22) 이후 **운영에 이미 배포된** DDL 7건을 사본에 재생. 적용 전엔 이게 전부 "운영에 없는 컬럼"으로 잡혀 진짜 미적용 항목을 가렸다. |
| `ALIGN_dev_missing_tables_20261220.sql` | `linkfit` | 운영엔 있고 **로컬에만 없던** `iap_purchases`/`post_images` 생성. 둘 다 lof-backend 코드가 실제로 쓰는 테이블이라 로컬에서 깨져 있었다. |

### 정렬 후 남은 차이 (전부 의도된 것)

- `onepoint_requests.note` — 로컬에만 있는 죽은 컬럼. 매퍼는 운영에도 있는 `notes`를 쓴다. 지우려면 DROP이라 별도 승인 대상.
- `payment_method.id` — 로컬 `bigint unsigned` vs 운영 `int unsigned`. 참조 FK 없음, 5행. 실질 영향 없어 맞추지 않는다.
- `users.grade` — 운영에만 있는 레거시 컬럼. 코드 미사용.
- `message` / `message_recipient` / `members` / `exercises_backup_*` / `crm_feedback_tickets_orphan_backup_*` — 운영에만 남은 레거시·백업 테이블. 코드가 테이블로 참조하지 않는 것을 grep으로 확인함. DROP은 별도 승인 대상.
- `exercises` 인덱스 구성 차이(운영=단일 3개, 로컬=복합 2개) — 성능 특성만 다르고 커버리지는 동등.

### 아직 운영 미적용인 진짜 마이그레이션

`docs/sql/`(상위 폴더)에 남아 있는 아래 파일들. 2026-12-20에 덤프 사본에 2회 연속
적용해 멱등성과 결과 스키마를 검증했으나 **운영 적용은 사람 승인 후 별도로** 해야 한다.

- `PROD_DEPLOY_20261212_locker_numbering.sql` — `locker_zone.numbering_axis` / `numbering_direction`
- `PROD_DEPLOY_20261212_product_package_gx.sql` — `product_package.gx_enabled` / `gx_duration_months` / `gx_duration_days`
- (lof-backend) `PROD_DEPLOY_20261212_exercises_source_code.sql` — `exercises.source_code`. **로컬에도 아직 미적용**이라 이번 정렬 대상이 아니었다.

---

## 엑셀 일괄등록 누락 매출 백필 (2026-12-20)

`BACKFILL_import_sales_20261220.sql` — **로컬 전용. 운영 미적용(지시에 따름).**

엑셀 일괄등록이 `recordSale()` 경로를 타지 않아 이관 이용권이 매출에 전혀 안 잡히던
버그의 **과거 데이터**를 메운다. 코드 수정(`SaleRecorder` 분리 + import 3개 지점 호출)은
같은 날 함께 했고, 그 수정은 앞으로 들어올 건만 처리한다.

- 대상: `paid_amount > 0` 인 행만. 엑셀 템플릿에 락커·운동복 금액 컬럼이 아예 없어
  그쪽은 전부 0원이고, 0원 행을 만들면 매출 내역에 유령 행만 쌓인다.
- 매출 인식일: `membership.start_date`(실제 구매일). 이관 실행일이 아니다.
- 멱등성: `(gym_id, user_id, type, start_date, paid_amount)` 조합으로 판정.
  대상 데이터에 이 조합 중복이 0건인 것을 확인하고 선택했다.
- 짐투투(gym_id=3) 결과: 92건 / 45,747,000원이 `sale`·`crm_sales`·`settlement_ledger`
  세 테이블에 동일 합계로 기록됨. 2회 연속 실행해 증가분 0건 확인.

### 이 작업에서 드러난 데이터 제약 2가지

1. **엑셀의 '상품명'(G열)은 DB에 저장되지 않는다.** `membership` 테이블에 `product_name`
   컬럼 자체가 없어 등록 시점에 버려진다. 그래서 백필은 유형 라벨(이용권/PT/락커/운동복/GX)만
   쓴다. 원래 상품명을 살리려면 원본 엑셀이 필요하다.
2. **`membership.memo`에 회원 주소가 들어 있다** (운동복 35건 — 엑셀 메모(U열)에 주소를
   적어 보낸 것으로 보임). 그대로 `sale.memo`/`crm_sales.note`로 옮기면 매출 화면과 CSV
   내보내기로 개인정보가 번지므로, 백필은 메모를 복사하지 않고 고정 표식만 넣는다.
