# 로컬 테스트 환경 — 셋업 확인 및 테스트 방법

> 대상: lof-admin을 로컬에서 띄워 짐투투(TT22) 매출 문제를 재현·검증하려는 개발자
> 최종 점검: 2026-12-20

---

## 1. 현재 로컬 환경 (점검 완료)

| 항목 | 확인된 값 |
|---|---|
| MariaDB | **12.3.2** (`localhost:3306`) |
| DB 타임존 | `SYSTEM` = UTC+09:00 (**KST**) |
| 스키마 | `linkfit`(개발용), `linkfit_prod_check`(운영 덤프 사본, 2026-10-22 기준) |
| 접속 계정 | `linkfit` / `link_fit!` (`application-dev.yml`) |
| 포트 | `17579`, 프로파일 `dev` |
| `./gradlew test` | BUILD SUCCESSFUL (`--rerun-tasks`로 강제 재실행 확인) |

> ⚠️ `CLAUDE.md`에는 MariaDB **10.11.14**로 적혀 있는데 로컬 실제 버전은 12.3.2다. 문서 드리프트.
> 운영 버전은 별도 확인 필요.

> ⚠️ **운영 DB는 UTC, 로컬은 KST다.** DB `DEFAULT current_timestamp()`로 채워지는 컬럼은
> 운영에서 UTC, Java `LocalDateTime.now()`로 채워지는 컬럼은 KST가 된다.
> **날짜 경계가 하루 밀리는 종류의 버그는 로컬에서 재현되지 않는다.**

### 지점 / 로그인 계정

| 지점코드 | gym_id | 지점명 | 아이디 | 역할 | 비밀번호 |
|---|---|---|---|---|---|
| `LF01` | 1 | LINK_Fit 본점 | `admin` | gym_admin | `admin1234` |
| `LF01` | 1 | LINK_Fit 본점 | `administrator` | super_admin | (미확인) |
| `TT22` | 3 | 짐투투 헬스&PT | `admin` | gym_admin | `admin1234` |
| `TT22` | 3 | 짐투투 헬스&PT | `gymtwo2@naver.com` | trainer | 앱 비밀번호 위임(`user_auth`) |
| `LF02` | 101 | LINK_Fit 강남점 | — | — | **CRM 계정 없음 → 로그인 불가** |

- `TT22/admin`의 비밀번호는 시드 스크립트가 `LF01/admin`의 해시를 복사하므로 **항상 LF01과 같다.**
  LF01 비밀번호를 바꾸면 시드를 다시 실행해야 TT22도 따라 바뀐다.
- 로그인은 **지점코드 + 아이디 + 비밀번호** 3개를 모두 본다(`AuthApiController.login`).
  그래서 LF01과 TT22에 같은 `admin` 아이디가 공존해도 충돌하지 않는다.

### 마이그레이션 적용 상태 (로컬)

| 컬럼 | 상태 |
|---|---|
| `product_package.gx_enabled` / `gx_duration_months` / `gx_duration_days` | ✅ 적용 |
| `locker_zone.numbering_axis` / `numbering_direction` | ✅ 적용 |

> 이 둘(`docs/sql/PROD_DEPLOY_20261212_*.sql`)은 2026-12-20에 로컬에 적용했다.
> 그 전까지 로컬엔 `gx_*` 컬럼이 없어서 `ProductPackageMapper`의 INSERT/UPDATE가 실패했고,
> **상품 패키지 등록·수정이 로컬에서 그대로 깨져 있었다.**
> 두 파일은 아직 `docs/sql/`에 남아 있다 — 이 저장소 규칙상 "운영 미적용"이라는 뜻이므로,
> **운영 DB에도 `gx_enabled`가 있는지 확인이 필요하다.**

---

## 2. 처음부터 셋업하기

### 2-1. 운영 덤프 복원 (`linkfit_prod_check`가 없을 때만)

```bash
mysql -u linkfit -p -e "CREATE DATABASE IF NOT EXISTS linkfit_prod_check
  DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_general_ci"
mysql -u linkfit -p linkfit_prod_check < <운영덤프.sql>
```

### 2-2. 미적용 마이그레이션 반영

```bash
cd lof-admin
mysql -u linkfit -p linkfit < docs/sql/PROD_DEPLOY_20261212_product_package_gx.sql
mysql -u linkfit -p linkfit < docs/sql/PROD_DEPLOY_20261212_locker_numbering.sql
```
둘 다 재실행 안전하다(이미 있으면 "건너뜀"만 출력).

### 2-3. 짐투투(TT22) 데이터 시드

```bash
mysql -u linkfit -p linkfit < docs/sql/local/LOCAL_SEED_gym3_tt22_20261220.sql
```

끝에 출력되는 검증값이 아래와 같으면 정상이다.

| 테이블 | 기대 건수 | 기대 금액 |
|---|---|---|
| `user_gym` / `users` | 298 / 298 | — |
| `membership` | **131** | **₩45,747,000** |
| `member_tickets` | 293 | — |
| `sale` / `crm_sales` / `settlement_ledger` | **0 / 0 / 0** | 0 |

마지막 줄의 **매출없는_회원권_건수 = 131 / 집계안되는_금액 = 45,747,000**이 재현하려는 문제 상태다.

### 2-4. 서버 기동

```bash
cd lof-admin
./gradlew bootRun     # http://localhost:17579
```

---

## 3. 테스트 방법

### 3-1. 화면으로 (권장 — 실제 사용자 경로)

1. `http://localhost:17579/login` 접속
2. 지점코드 `TT22` / 아이디 `admin` / 비밀번호 `admin1234`
3. **매출 관리(`/revenue`)** → 기간을 2026-08-01 ~ 오늘로 잡아도 **₩0**
4. **회원 관리(`/members`)** → 회원 297명, 이용권은 정상 표시
5. 아무 회원이나 열어 **상품구매** 또는 **개별 상품 부여** → 매출 관리에 즉시 반영됨

> 클릭·모달이 관련된 버그는 curl로 잡히지 않는다. 그런 경우는 headless Chrome + CDP로
> 실제 클릭을 재현해 확인할 것.

### 3-2. API로 (빠른 확인)

```bash
# 로그인해서 쿠키 저장
curl -s -c /tmp/ck.txt -X POST http://localhost:17579/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"branchCode":"TT22","username":"admin","password":"admin1234"}'

# 매출 요약 — 시드 직후엔 전부 0
curl -s -b /tmp/ck.txt \
  'http://localhost:17579/api/revenue?startDate=2026-01-01&endDate=2026-12-31'

# 회원 집계
curl -s -b /tmp/ck.txt http://localhost:17579/api/members/summary
```

### 3-3. JWT를 직접 발급해서 (로그인 없이 / 다른 지점으로 교차 검증)

비밀번호를 모르는 계정이나 임의의 `gymId`로 테스트해야 할 때 쓴다.
`app.jwt.secret`(`application-dev.yml`)으로 직접 서명하면 된다.
클레임은 `sub`(crm_users.id) / `branchCode` / `username` / `role` / `gymId`,
알고리즘은 키 길이상 **HS512**다.

지점 분리(다른 지점 데이터가 안 보이는지) 검증은 **`gymId`만 바꿔 같은 API를 두 번 호출**해
결과가 완전히 갈리는지 보는 방식으로 한다.

### 3-4. 매출 기록이 실제로 남는지 검증

```sql
SELECT 'sale', COUNT(*), SUM(amount)       FROM sale              WHERE gym_id=3
UNION ALL SELECT 'crm_sales', COUNT(*), SUM(amount)       FROM crm_sales         WHERE gym_id=3
UNION ALL SELECT 'ledger',    COUNT(*), SUM(gross_amount) FROM settlement_ledger WHERE gym_id=3;
```

정상 경로(회원 상세 → 상품 부여)로 등록하면 **3개 테이블에 각각 1건씩** 생긴다.
`settlement_ledger`는 `channel='COUNTER'`, `status='PAID'`,
`external_transaction_id='COUNTER-<sale.id>'` 형태다.

### 3-5. 초기화

```bash
mysql -u linkfit -p linkfit < docs/sql/local/LOCAL_SEED_gym3_tt22_20261220.sql
```
테스트로 만든 매출·이용권까지 전부 지우고 시드 직후 상태로 되돌린다.

---

## 4. 시드 데이터로 확인된 사실

짐투투 데이터는 **2026-08-26 하루에 엑셀로 일괄등록**된 것이고, 그 경로
(`MyBatisMemberImportService`)는 `membership` 행만 만들고 `recordSale()`을 타지 않는다.
그래서 다음이 전부 비어 있다.

| 증상 | 상태 |
|---|---|
| 매출 3개 테이블 | 131건 ₩45,747,000이 **전부 미기록** |
| PT 횟수 | PT 이용권 5건의 `session_count`가 **전부 NULL**, 보유 회원의 `pt_sessions_left`도 **전부 0** → `/pt` 목록에 0명 |
| 운동복(ITEM) 금액 | 35건이 **전부 0원** |

→ PT는 매출뿐 아니라 **실제 사용 가능한 횟수 자체가 충전되지 않았다.** 트레이너 앱에서도
PT 회원으로 보이지 않는 상태다. 매출 보정과는 별개로 함께 다뤄야 한다.

---

## 5. 알려진 차이 / 주의

- **`/report-preview`는 로컬 `linkfit`이 아니라 `linkfit_prod_check`를 읽는다.**
  `application-dev.yml`의 `report.preview.schema: "linkfit_prod_check."` 때문이다.
  로컬에서 바꾼 데이터를 미리보기에 반영하려면 이 값을 비워야 하고,
  비우면 반대로 데이터가 거의 없는 LF01 화면이 비어 보인다.
- `/api/dashboard/members`와 `/api/members/summary`는 모집단·만료 정의가 서로 달라
  숫자가 다르게 나온다(의도된 차이, `CLAUDE.md` 3-1-11 참고).
- 시드는 `SELECT *` 복사에 의존한다. 다른 덤프를 복원해 두 스키마의 컬럼 구성·순서가
  달라지면, 스크립트 앞부분의 점검 쿼리가 해당 테이블을 출력한다. 그러면 그 테이블의
  INSERT를 `product_package`처럼 컬럼 명시 방식으로 바꿔야 한다.
- 시드가 건드리는 범위는 `gym_id=3`과 그 지점 소속 회원뿐이다. LF01/LF02 데이터는
  영향받지 않는다. **운영 DB에서는 절대 실행하지 말 것.**
