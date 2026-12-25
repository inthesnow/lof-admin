# 로컬 전용 테스트 시드 — ZZ99 가상 지점 (MAK 637명)

> **운영 DB에 절대 적용하지 않는다.** 원본 엑셀(`27_START.HERE` 시트)에도
> "개발자 로컬/테스트 전용, 운영 DB 직접 입력 금지"로 명시돼 있다.
> 이 디렉터리는 마이그레이션(`docs/sql/`)이 아니라 **로컬 시드 스크립트** 보관용이다.

## 무엇인가
`Linkonfit_MAK_가상운영_637명_20261223.xlsx`(워크스페이스 루트)의 합성 운영 데이터를
로컬 `linkfit` DB에 **지점코드 ZZ99**로 적재한다. 실제 회원/트레이너 개인정보는 들어있지
않다(이름은 가상, 연락처는 `010-9900-xxxx` 합성, 이메일은 `.invalid` 도메인).

| 항목 | 값 |
|---|---|
| 지점 | `ZZ99` / 에이전트 MAK 가상운영점 (`gym.id`는 적재 시점 auto_increment) |
| CRM 로그인 | 지점코드 `ZZ99` / 아이디 `admin` / 비밀번호 `admin1234` |
| 트레이너 CRM 계정 | 아이디 `zz99_t01` ~ `zz99_t05` (앱 비밀번호 위임 검증, 역시 `admin1234`) |
| 앱 계정 | 앱연결 회원 382명 + 트레이너 5명에 `user_auth`(provider=email) 생성, 비밀번호 `admin1234` |
| user_id 규칙 | 회원 `zz99_m0001`~`zz99_m0637`, 트레이너 `zz99_t01`~`zz99_t05` |

## 실행 방법 (2단계)
auto_increment로 생기는 id(상품/루틴/대화방)를 뒤 단계에서 참조하므로 두 번에 나눠 넣는다.

비밀번호는 이 저장소에 적지 않는다 — 셸에서 `SEED_DB_PASS`로 넘긴다.

```bash
cd docs/seed-local
XLSX=/Users/lof/workspase/Linkonfit_MAK_가상운영_637명_20261223.xlsx
export SEED_DB_PASS='<로컬 linkfit 계정 비밀번호>'

python3 zz99_mak_seed.py "$XLSX" a > /tmp/zz99_a.sql
mysql -ulinkfit -p"$SEED_DB_PASS" linkfit < /tmp/zz99_a.sql

python3 zz99_mak_mkmap.py                        # -> zz99_map.json (상품/루틴/대화방 id 맵)

python3 zz99_mak_seed.py "$XLSX" b zz99_map.json > /tmp/zz99_b.sql
mysql -ulinkfit -p"$SEED_DB_PASS" linkfit < /tmp/zz99_b.sql
```

`zz99_mak_mkmap.py`는 `mysql` CLI를 직접 호출한다 — `SEED_DB_PASS`는 필수이고,
`SEED_DB_USER`/`SEED_DB_NAME`은 기본값(`linkfit`/`linkfit`)을 환경변수로 덮어쓸 수 있다.
**재실행 안전** — phase a 맨 앞에서 ZZ99 범위(`gym_id` = ZZ99, `user_id LIKE 'zz99\_%'`)만
지우고 다시 넣는다. 다른 지점 데이터는 건드리지 않는다.

## 시트 → 테이블 매핑
| 시트 | 테이블 | 건수 |
|---|---|---|
| 03_트레이너 | `users`(TRAINER)+`user_profiles`+`user_gym`+`user_auth`+`crm_users`(trainer) | 5 |
| 04_회원 | `users`(MEMBER)+`user_profiles`+`user_gym`+`user_auth`(앱연결만)+`trainer_members`+`crm_member_notes` | 637 |
| 05_상품 | `product` | 45 |
| 06_회원권계약 | `membership` type=MEMBERSHIP | 1,207 |
| 07_PT계약 | `membership` type=PT (+ `user_profiles.pt_sessions_left` 합산) | 283 |
| 08_부가상품 | `membership` type=LOCKER / ITEM(운동복) | 774 |
| 09+10 스케줄·대상회원 | `trainer_schedules`(PT/OT) · `consult`(상담) | 3,127 / 373 |
| 12_출석 | `attendance` (PT수업→PT, 개인운동→GENERAL) | 6,558 |
| 13·14 루틴 | `routines` · `routine_target_members` | 30 / 341 |
| 15_루틴이행 | `exercise_records` (완료분만) | 5,561 |
| 16_질문답변 | `message_conversation` · `chat_message` | 334 / 1,988 |
| 21_결제등록 | `sale` · `crm_sales` | 2,264 / 2,264 |

**미매핑** — 대응 테이블이 없는 시트: 11_수업일지(12_출석 PT수업과 동일 집합),
17_관계관리이력, 18~20 영업기회/참여자/컨택이력, 22~26 목표·주간/월간보고·월별회원현황.
이 영역은 리포팅 지시서의 `report_*`(계산 결과) 도메인이라 원천 테이블이 없다.

## 적재 후 실측 검증 (01_요약 시트와 대조)
| 지표 | 시트 | DB |
|---|---|---|
| 2026-10/11/12 PT 등록매출 | 55,327,800 / 40,352,400 / 40,559,200 | 동일 |
| 2026-10/11/12 FC 등록매출 | 26,129,000 / 22,392,000 / 13,731,000 | 동일 |
| 2026-10/11/12 부가상품 | 3,465,000 / 3,674,000 / 1,710,500 | 동일 |
| 월별 방문회원 | 427 / 419 / 425 | 동일 |
| 월별 질문 회원·건수 | 218·312 / 240·364 / 254·372 | 동일 |
| PT 회원 / 앱 연결 | 223 / 382 | 동일 |

CRM 대시보드의 "유효 회원"(596)은 시트의 `회원상태=유효`(554)와 다르다 — CRM은
락커·운동복을 포함한 모든 이용권 중 하나라도 만료 전이면 유효로 세기 때문이며, 정의 차이지
적재 오류가 아니다.

## 추가 시드 — 진행한 PT/OT 수업 (`zz99_lessons_seed.py`, 2026-12-25)
엑셀에 없어서 비어 있던 "수업을 진행하고 세션을 썼다"는 기록을 채운다. **phase a/b 뒤에
실행한다** — phase a가 ZZ99 범위의 `attendance`를 지우고 다시 넣는데, 이 스크립트는 그
`attendance`를 입력으로 삼는다(순서가 바뀌면 PT 차감 로그가 비거나 OT 출석이 날아간다).

```bash
cd docs/seed-local
export SEED_DB_PASS='<로컬 linkfit 계정 비밀번호>'
python3 zz99_lessons_seed.py > /tmp/zz99_lessons.sql
mysql -ulinkfit -p"$SEED_DB_PASS" linkfit < /tmp/zz99_lessons.sql
```

| 넣는 것 | 테이블 | 건수 | 어떻게 |
|---|---|---|---|
| PT 세션 차감 | `ticket_logs` (PT/USE) | 1,782 | `attendance`(type=PT)에서 1:1 파생, 차감 시각 = 체크인 +1h |
| OT 수업 | `class_session`(type='OT') + `class_attendee`(attended=1) | 271 / 271 | 회원구분 OT 414명 중 240명, 2026-10-01~12-23 임의 날짜 |
| OT 출석 | `attendance` (type='OT') | 271 | 수업 시작 3~12분 전 체크인 |

**왜 PT는 난수가 아니라 파생인가** — 리포트의 "예상 소진일"은 `ticket_logs`의 PT/USE 건수만
본다. 날짜를 따로 지어내면 "수업은 안 했는데 세션만 빠진 날"이 생겨 `attendance`와 어긋난다.
실제로 진행한 PT 수업이 이미 1,782건 들어 있으므로 그 날짜가 곧 세션을 쓴 날짜다.

**잔여 세션은 건드리지 않는다** — `pt_sessions_left`를 차감분만큼 깎으면 위 "PT 회원 223"
대조가 깨진다. 계약 잔량(엑셀 기준)과 사용 로그(파생)는 리포트가 각각 따로 읽으므로 계산에는
문제가 없다. 다만 "잔량 = 계약 - 사용"이 성립하지는 않는 합성 데이터라는 점은 알고 있어야 한다.

**OT를 `trainer_schedules`에 넣지 않는 이유** — 그 테이블의 `type`은 `enum('PT','ONE_POINT')`라
OT 값 자체가 없다. 기존 테이블 스키마 변경은 지시서가 금지하고, 원포인트로 섞어 넣으면 원포인트
레슨 통계가 오염된다. 그래서 수업 관리가 쓰는 `class_session`(type은 varchar)에 넣는다.

### 적재 결과 (기준일 2026-12-25)
| 지표 | 값 |
|---|---|
| PT 보유자 / 추정 가능 / 소진 임박(월간) | 219 / 198 / 23 |
| 소진 임박(주간) | 10 |
| 예상 세일즈 대상 | 54명 (회원권 만료 32 + PT 소진 23, 중복 1) |

추정 불가 21명은 PT 잔량은 있는데 이번 구간에 수업 기록이 없는 회원 — 리포트가 "추정 불가"로
보여주는 상태를 확인하려고 일부러 남겨 뒀다.
