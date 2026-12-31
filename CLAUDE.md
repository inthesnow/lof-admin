# LINK_Fit Admin — CLAUDE.md

> **📁 과거 마이그레이션 SQL 파일에 대하여 (2026-11-16)**
> 아래 본문이 파일명으로 인용하는 `docs/sql/*.sql` 중 **운영 적용이 끝난 것은 삭제**했습니다.
> 내용은 git 히스토리에 그대로 있습니다 —
> `git log --all --diff-filter=D --name-only -- 'docs/sql/*'` 로 찾고
> `git show <commit>:docs/sql/<파일명>` 으로 열람하세요.
> `docs/sql/`에 **남아 있는 파일은 아직 운영 미적용**이라는 뜻입니다. (`docs/sql/README.md` 참고)



헬스장 관리자 웹 어드민 프로젝트. LINK_Fit 앱의 백오피스로, 회원/직원/수업/출석/상담/매출/상품/메시지/CRM/피드백 등을 통합 관리한다.

---

## 기술 스택

| 항목 | 내용 |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.0.4 |
| Security | Spring Security 7.x (JWT, Stateless) |
| Template | Thymeleaf (SSR) |
| Persistence | MyBatis + MariaDB (DB 연동 완료) |
| Build | Gradle 8.14 |
| Port | **17579** |
| 계정 | `admin` / `admin1234` (DB 기반, BCrypt 해싱) |

---

## DB 연결 정보

| 항목 | 값 |
|---|---|
| DBMS | MariaDB 10.11.14 |
| Host | `localhost` |
| Port | `3306` |
| Database | `linkfit` |
| Username | `linkfit` |
| Password | `link_fit!` |
| Profile | `dev` (기본값, `application.yml`에 설정됨) |

> 연결 설정 파일: `src/main/resources/application-dev.yml`
> 실제 앱 서비스 DB(`linkfit`)를 공유하여 사용한다.
> DDL 상세는 `docs/sql.md` / `docs/database.md` 참고.

### 어드민 전용 테이블

| 테이블 | 설명 |
|---|---|
| `admin_user` | 어드민 로그인 계정 |
| `product` | 상품/이용권 |
| `membership` | 회원권 구매 이력 |
| `member_freeze` | 유증(정지) 기록 |
| `class_session` | 그룹/PT 수업 (어드민 독립 사용) |
| `class_attendee` | 수업 신청자 |
| `attendance` | 출석 기록 |
| `consult` | 상담 기록 |
| `sale` | 매출 내역 |
| `gym_setting` | 헬스장 운영 설정 |

### 앱 DB 테이블 (재사용)

| 테이블 | 어드민 도메인 매핑 |
|---|---|
| `users` (role=MEMBER) | `member` |
| `users` (role=TRAINER) | `staff` |
| `user_profiles` | member/staff 상세 정보 (tier, member_type, trainer_id 등) |
| `member_tickets` | 티켓 잔량 (ONE_POINT / FEEDBACK / PHOTO / VIDEO) |
| `ticket_logs` | 티켓 지급·차감 이력 |
| `ticket_purchases` | 티켓 구매 이력 |
| `trainer_schedules` | 트레이너 PT·OT 일정 |
| `message_conversation` + `chat_message` | 실제 앱 쪽지/공지 (category: '공지'/'이벤트') |

---

## 프로젝트 구조

```
src/main/java/com/linkfit/admin/
├── LinkFitAdminApplication.java
├── common/
│   └── ApiResponse.java              ← 공통 REST 응답 래퍼 record
├── config/
│   ├── SecurityConfig.java           ← JWT Stateless 보안 설정 (CSRF 비활성, CORS 설정)
│   └── MyBatisConfig.java            ← Spring Boot 4.x MyBatis 수동 설정
├── controller/
│   ├── LoginController.java          ← GET /login, GET /dashboard (페이지 반환)
│   ├── PageController.java           ← 나머지 메뉴 페이지 GetMapping 모음
│   └── api/                          ← @RestController (JSON 반환)
│       ├── AuthApiController.java    ← POST /api/auth/login, /api/auth/logout
│       ├── DashboardApiController.java
│       ├── MemberApiController.java
│       ├── StaffApiController.java
│       ├── ClassApiController.java
│       ├── AttendanceApiController.java
│       ├── ConsultApiController.java
│       ├── ProductApiController.java
│       ├── MessageApiController.java
│       ├── RevenueApiController.java
│       ├── MembershipApiController.java
│       ├── PtApiController.java
│       ├── ReRegistrationApiController.java
│       ├── SettingApiController.java
│       ├── StatsApiController.java
│       ├── FeedbackApiController.java
│       ├── CrmInboxApiController.java
│       ├── CrmSalesApiController.java
│       ├── CsTicketApiController.java
│       ├── AnnouncementApiController.java
│       ├── LockerApiController.java        ← 라커 구역/배치/배정 (신규)
│       ├── GymJoinRequestApiController.java ← 헬스장 가입 승인 (신규)
│       ├── PaymentMethodApiController.java  ← 결제수단 관리 (신규)
│       └── ProductPackageApiController.java ← 상품 패키지 구성 (신규)
├── domain/                           ← VO/DTO (getter/setter 방식)
│   ├── AdminUser.java
│   ├── Member.java / Staff.java / ClassSession.java / ClassAttendee.java
│   ├── Attendance.java / Consult.java / Product.java / Message.java / Sale.java
│   ├── Membership.java / MemberFreeze.java / MemberTicket.java
│   ├── PtMember.java / ReRegistration.java / GymSetting.java / TicketSettings.java
│   ├── CrmUser.java / CrmAnnouncement.java / CrmCsTicket.java / CrmDailyStats.java
│   ├── CrmMemberNote.java / CrmMemberTag.java / CrmMembershipHistory.java / CrmMessage.java / CrmSale.java
│   ├── FeedbackRequest.java / FeedbackTicket.java
│   ├── TicketLog.java                ← 티켓 지급/차감 이력 (구독권/티켓 관리 "사용내역" 탭)
│   ├── Locker.java / LockerZone.java ← 라커 구역(zone)·개별 라커
│   ├── GymJoinRequest.java / GymJoinRequestLog.java ← 헬스장 가입 승인
│   ├── PaymentMethod.java            ← 결제수단 관리
│   └── ProductPackage.java           ← 상품 패키지(이용권/PT/락커/운동복 구성)
├── service/                          ← 서비스 인터페이스
├── service/mybatis/                  ← MyBatis 구현체 (현재 사용 중)
│   ├── MyBatisMemberService.java
│   ├── MyBatisStaffService.java
│   └── ... (전 도메인 구현 완료)
├── mapper/                           ← MyBatis @Mapper 인터페이스 (28개)
├── security/
│   ├── JwtUtil.java                  ← JWT 생성/검증 (JJWT)
│   ├── JwtCookieFilter.java          ← 쿠키에서 crm_token 추출 → SecurityContext 세팅
│   └── CrmUserDetails.java           ← UserDetails 구현체
├── service/
│   └── AdminUserDetailsService.java  ← (미사용 — 아래 "알려진 이슈" 참고)
├── scheduler/
│   └── DailyStatsScheduler.java      ← 일별 통계 자동 집계
└── exception/
    └── GlobalExceptionHandler.java   ← @ControllerAdvice, 404/500 처리

src/main/resources/
├── application.yml                   ← server.port=17579, profiles.active=dev
├── application-dev.yml               ← 로컬 DB 접속 정보, JWT 설정, CORS 설정
├── application-prod.yml              ← 환경변수 ${DB_URL} 방식
├── mapper/                           ← MyBatis XML (28개, 전 도메인 작성 완료)
├── static/css/
│   ├── common.css                    ← 사이드바/레이아웃/테이블/모달 공통 스타일
│   ├── dashboard.css                 ← 대시보드 전용 + 스켈레톤 UI
│   └── login.css                     ← 로그인 전용
└── templates/
    ├── fragments/sidebar.html        ← Thymeleaf 재사용 사이드바
    ├── login.html / dashboard.html
    ├── members.html / staff.html / classes.html / attendance.html
    ├── consults.html / revenue.html / products.html / messages.html
    ├── pt.html / settings.html / reregistration.html / feedback.html
    ├── inbox.html / cs.html / crm-sales.html / announcements.html
    ├── lockers.html                  ← 라커 관리 (구역별 배치/배정)
    ├── gym-requests.html             ← 헬스장 가입 승인
    └── error/404.html / error/500.html
```

---

## 아키텍처 패턴

### 인증 방식 — JWT (Stateless)
Spring Security 세션 없이 JWT 쿠키(`crm_token`) 기반으로 동작한다.
`JwtCookieFilter`가 모든 요청에서 쿠키를 추출해 `SecurityContextHolder`에 인증 정보를 세팅한다.
로그인/로그아웃은 `POST /api/auth/login`, `POST /api/auth/logout`으로 처리한다.

`AuthApiController`가 `CrmUserService`(→ `crm_users` 테이블)로 직접 아이디/비밀번호를 검증하고
JWT를 발급하는 구조 — Spring Security의 `AuthenticationManager`/`UserDetailsService` 경로를 타지 않는다.
`AdminUserDetailsService`(`admin_user` 테이블 기반)는 과거 로그인 방식의 잔재로, 현재는 어디서도
호출되지 않는 미사용 코드다.

```java
// JWT 클레임 구조
sub: userId (crm_users.id, CHAR(36) UUID)
branchCode, username, role, gymId
```

### REST API 응답 형식
모든 API는 `ApiResponse<T>` record를 사용한다.

```java
ApiResponse.ok(data)       // { success: true, message: "ok", data: ... }
ApiResponse.ok()           // data: null
ApiResponse.error("메시지") // { success: false, message: "...", data: null }
```

### 사이드바 fragment 사용법
모든 페이지는 `fragments/sidebar.html`을 `th:replace`로 삽입한다.

```html
<aside th:replace="~{fragments/sidebar :: sidebar('members')}"></aside>
```

activePage 값: `dashboard` / `members` / `staff` / `classes` / `attendance` / `consults` / `revenue` / `products` / `messages` / `pt` / `reregistration` / `feedback` / `lockers` / `gym-requests` / `inbox` / `cs` / `crm-sales` / `announcements` / `settings`

### 프론트엔드 데이터 흐름
페이지 렌더링은 Controller → Thymeleaf SSR.
동적 데이터(날짜 변경, 탭 전환, 테이블 갱신 등)는 각 페이지의 인라인 JS에서 `fetch()`로 REST API를 호출한다.
인증은 쿠키로 자동 전달되므로 `credentials: 'include'` 설정 필요.

---

## ⚠️ 알려진 이슈 (2026-07-15 검토 기준)

### 1. CRM 테이블 17개 — ✅ 로컬 DB 적용 완료, 운영(prod) DB도 적용 확인됨(2026-11-04 재확인)
`docs/sql.md`에 CRM 전용 테이블(`crm_*`) 18개 DDL이 작성돼 있었는데, 로컬 `linkfit` DB엔
`crm_users` 1개만 실제로 존재하는 상태였다 (문서엔 "적용 완료"로 잘못 기록돼 있었음).
2026-07-15에 dry-run으로 충돌 여부를 검증(문제 없음 확인)한 뒤 **로컬 DB에 나머지 17개를 실제로 적용**했다
(90개 → 107개 테이블). 회원 담당 트레이너 지정, CRM 메모/태그, 피드백 요청·티켓, 재등록 관리, CRM 매출,
CS 티켓, 공지사항, CRM 쪽지함, 일별 통계 배치 등은 이제 로컬에서 정상 동작할 것으로 예상된다
(실제 기능 동작 재검증은 아직 안 함).
~~**운영 DB는 아직 미적용**~~ — 2026-11-04에 운영 DB 덤프(2026-10-22 기준)를 직접 조회해
재확인한 결과 `crm_*` 테이블 19개가 이미 존재함. 이 노트가 작성된 이후 어느 시점(별도 세션/수동
배포로 추정, 이 CLAUDE.md에 기록이 안 남음)에 이미 운영에도 적용된 것으로 보임 — 더 이상 할 일
없음. (단, 이 재확인 작업 중 CRM 쪽 다른 세부 항목 — 매니저/직원 role, 재등록 메모 테이블 —
은 실제로 여전히 운영 미적용 상태였음, 아래 "### 3-1-25" 참고.)
상세 내역은 `docs/db.md`의 2026-07-15 항목들 참고.

### 2. 역할 기반 인가(Authorization) 미구현
JWT에 `role`(super_admin/gym_admin/trainer/manager/employee) 클레임이 있고 `ROLE_xxx`
GrantedAuthority까지 만들지만, `SecurityConfig`는 `anyRequest().authenticated()`뿐이라
`@PreAuthorize`/`hasRole` 같은 진짜 역할 검사는 코드베이스에 없다. 로그인만 하면 역할 무관하게
모든 API 호출 가능 — **단, `employee` role 하나만 예외**: `LockedCategoryInterceptor`가
role을 직접 확인해서 `LockableCategories` 전체를 하드코딩으로 차단한다(2026-08-24, 아래
"매니저/직원 계정" 항목 참고). Spring Security의 역할 기반 인가는 여전히 미구현이고, 이건
그 인터셉터 하나에 한정된 별도의 임시방편 차단이다 — 다른 곳에 role 검사를 추가하고 싶으면
이 인터셉터를 참고하되, 진짜 `hasRole` 기반 인가가 필요해지면 별도로 설계해야 함.

### 3. 지점(gym) 스코핑이 일부 컨트롤러에서만 적용됨
`Crm*Mapper` 계열(2026-06-08 이후 작성분)은 쿼리에 `gym_id` 필터가 있지만, `MemberApiController`/
`RevenueApiController`/`SettingApiController` 등 기존 컨트롤러는 `gymId` 파라미터 자체가
없어 전체 지점 데이터를 필터 없이 조회한다. 현재 지점이 `LF01` 1개뿐이라 실사용 영향은 없지만,
2번째 지점이 생기면 지점 간 데이터가 섞인다.
**2026-07-21에 `docs/multi-branch-expansion-issues.md`로 전수 재검증함 — 2번째 지점 추가 전 필독.**
(테스트용으로 `docs/sql/gym_lf02_seed_20260726.sql`에 LF02 시드 데이터가 있음.)

**2026-08-24, 실제 2번째 지점 발급 후 재현/수정** — potal에서 실제로 지점코드를 발급해 로그인해보니
대시보드(`/api/dashboard/members`)가 새 지점(회원 0명)인데도 기존 지점과 완전히 동일한 숫자를 보여줌.
`DashboardApiController.memberStats()`가 principal 자체를 안 받고, `DashboardMapper.xml`의
`memberStats`/`memberJoinStats` 쿼리가 `user_gym` 조인 없이 `users`/`user_profiles`만 봐서 전
지점 회원을 다 셌던 것 — 컨트롤러에 principal 추가 → 서비스/매퍼에 `gymId` 관통시켜 `user_gym`
조인(`gym_id=#{gymId} AND is_active=1`)을 추가해 수정. 실제로 신규 지점 계정으로 로그인해
0명으로 나오는 것, 기존 지점은 그대로 정상 집계되는 것까지 확인함.
**2026-08-24 시점엔 `classStats`/`revenueStats`/`revenueDetail`/`attendanceStats`/`appUsageCount`/
`routineComplianceStats`와 `Attendance`/`Consult`/`Revenue`/`Product`/`Class`/`Staff`/`Pt`/
`ReRegistration`/`Membership` 컨트롤러 전체를 "확인만 하고 손대지 않음"으로 남겨뒀었는데,
2026-08-25에 전부 마저 고침** — 아래 2026-08-25 항목 참고. `Setting`(`gym_setting`/`gym_holiday`/
`gym_banner`)만 여전히 스키마 자체에 gym_id가 없어 미해결로 남음(아래 참고).

**2026-08-24, "담당 트레이너 지정" 드롭박스가 전 지점 트레이너를 다 보여주던 문제** — 위와
같은 지점 발급 재현 과정에서 함께 발견. `MemberApiController.trainerOptions()`가
`staffService.findAll("TRAINER", 0, 200)`을 호출하는데 이 메서드 자체에 gymId 파라미터가
없어 시스템 전체 트레이너를 다 내려주고 있었음 — 신규 지점 관리자가 다른 지점 트레이너를
자기 회원의 담당으로 잘못 지정할 수 있는 상태였음. `StaffService.findTrainerOptions(gymId)`를
새로 추가(`user_gym` 조인, 기존 `findAll`/`count`는 손대지 않음 — `/staff` 페이지의 다른 용도와
섞이지 않도록 전용 메서드로 분리)하고 컨트롤러가 `principal.getGymId()`를 넘기도록 수정.
실제로 신규 지점은 빈 목록, 기존 지점은 정상 노출되는 것까지 확인함.

**2026-08-25, 위 2026-08-24 항목에서 "확인만 함"으로 남겨뒀던 나머지 전부 수정** — 로그아웃
버튼(위 6번), 신규 지점 대시보드 회원 수(위 3번 2026-08-24 항목), 트레이너 드롭박스(바로 위)를
고치는 과정에서 지점 간 데이터가 전혀 분리되지 않는 컨트롤러가 훨씬 많다는 게 드러나서, "지점코드가
다른 로그인의 경우 관리자페이지가 겹치면 안 된다"는 원칙에 따라 발견된 전부를 마저 고쳤다.

1. **`docs/sql/gym_id_backfill_20260820.sql` 적용** — 작성만 되고 실행되지 않은 채 남아있던
   마이그레이션을 로컬에 실제로 적용. `product`/`product_package`/`membership`/`member_tickets`/
   `trainer_schedules`/`attendance`/`consult`/`sale`/`class_session`/`member_freeze`/
   `staff_attendance`/`gym_banner`/`gym_holiday`/`gym_setting` 14개 테이블에 직접 `gym_id` 컬럼
   (FK + 인덱스)을 추가하고 기존 행은 `user_gym` 기준으로 백필. 마지막 단계(`gym_setting` LF02
   시드 행 INSERT)에서 `id`가 auto_increment가 아니라 고정값 PK라 `Duplicate entry '1'` 에러로
   멈춰서, `id`를 명시적으로 지정하는 보완 스크립트(`..._fixup_20260825.sql`)를 추가로 작성/적용함.
   (`gym_banner`/`gym_holiday`는 컬럼은 생겼지만 이번 라운드에서 컨트롤러 코드는 아직 안 고침 —
   `Setting` 컨트롤러 자체가 이 두 테이블을 아직 안 쓰고 있어서 실사용 영향 없음.)
2. **`Attendance`/`Consult`/`Revenue`(+ Dashboard 위젯)/`Product`/`Class`(+ Dashboard 위젯)
   컨트롤러 전체(9+6+10+5+13=43개 엔드포인트)** — gymId 관련 코드가 전혀 없던 상태에서 컨트롤러
   →서비스→매퍼 전 계층에 `principal.getGymId()`를 관통시킴. 위 백필로 직접 `gym_id`가 생긴
   테이블(`attendance`/`consult`/`sale`/`product`/`class_session`/`member_freeze`/
   `trainer_schedules`)은 `WHERE gym_id=#{gymId}`로, 아직 없는 테이블(`ticket_purchases`/
   `onepoint_requests`/`class_attendee`)은 `user_gym` 조인 또는 상위 엔티티(class_session) 검증으로
   스코핑. `DashboardMapper.xml`이 `revenueStats`/`revenueDetail`/`classStats` 쿼리를 `SaleMapper`/
   `ClassMapper`와 별도로 중복 보유하고 있어(위젯 전용), 두 곳 다 고쳐야 했음.
3. **`Staff` 컨트롤러(트레이너 CRUD 5개 + 출퇴근 5개)** — `findAll`/`count`/`findById`/`update`/
   `revokeTrainer`/`updateRole`에 `gymId` 추가(`user_gym` 조인). 트레이너 지정(`promoteToTrainer`)은
   원래 "대상자 본인이 앱에서 선택한 지점"을 그대로 쓰도록 설계돼 있었는데(승격시키는 관리자의
   세션 지점을 쓰면 트레이너 본인이 가입 안 한 지점 코드로 계정이 발급되는 문제가 있었어서), 정작
   **승격을 요청한 관리자의 지점과 대상자의 지점이 같은지 검사하는 코드가 없어서** A지점 관리자가
   B지점 회원을 B지점 트레이너로 지정할 수 있는 구멍이 있었음 — `callerGymId` 파라미터를 추가해
   불일치 시 거부하도록 수정. `staff_attendance`(백필로 직접 gym_id 생김)도 5개 메서드 전부 스코핑.
4. **`Pt` 컨트롤러(2개) + 그 안에서 파생된 `Membership` 컨트롤러 by-id 쓰기 구멍 6개** — PT
   목록/세션조정(`findPtMembers`/`adjustPtSessions`/`adjustServicePtSessions`)에 gymId를 추가하다가,
   `MemberMapper.insertMembership()`이 애초에 `gym_id` 컬럼 자체를 INSERT문에 넣지 않는다는 걸
   발견 — 1번 백필로 `membership.gym_id`가 `NOT NULL`이 된 상태라, **이 시점부터 이용권/PT/락커/
   운동복 등록(신규회원 등록, 엑셀 일괄 등록 전부 포함)이 전부 INSERT 실패로 깨져있었음**(실제
   서버 기동 후 재현 확인함 — 이번 세션에서 만든 회귀가 아니라 백필 마이그레이션 부작용). 
   `insertMembership`이 `gym_id`를 받아 채우도록 고치면서, `findMembershipById`/
   `updateMembershipEndDate`/`updateMembershipAmounts`/`markMembershipTransferred`/
   `deleteMembership`/`deleteMembershipsByMemberAndPackage`/`findMembershipsByMemberId`도 전부
   gymId 스코핑 — `MembershipApiController`의 이용권 삭제/기간조정/양도/종료일변경(by-id, 6개
   엔드포인트)에 gymId 파라미터 자체가 없던 것까지 같이 드러나서 함께 고침(다른 지점 이용권 id를
   알면 조회/수정/삭제가 가능한 상태였음). `GET /api/members/{id}/memberships`(회원상세 이용권
   이력 조회)도 같은 이유로 스코핑 추가.
5. **`ReRegistration` 컨트롤러 by-id 4개** — 목록/집계는 이미 `gym_id`로 스코핑돼 있었는데
   `findById`/`updateStatus`/`updateMemo`/`assign`엔 gymId 파라미터 자체가 없었음(다른 지점 UUID를
   알면 상태변경/메모/담당자배정이 가능).
6. **Dashboard `app-usage`/`routine-compliance` 위젯** — `exercise_records`/`trainer_members`엔
   gym_id가 없어 `user_gym` 조인으로 스코핑.
7. **실제 검증** — 로컬 admin 비밀번호를 임시로 알려진 값으로 바꾸고(검증 후 원복), 기존 지점
   LF01과 비어있는 LF02(2026-07-26에 만든 테스트용 지점, 회원/이용권/출근 데이터 전부 0건)
   양쪽 계정으로 실제 로그인해 위 1~6번 전부를 실제 HTTP 호출로 대조 검증함: 목록류(Staff/PT/
   ReRegistration/Dashboard 위젯)는 LF01엔 데이터가 보이고 LF02는 빈 목록/0건인 것, by-id
   쓰기류(이용권 기간조정·삭제, PT 세션조정, ReRegistration 상태변경, 트레이너 정보수정·역할변경)는
   LF02 계정으로 LF01의 실제 id를 넣어 호출해도 DB에 아무 변화가 없는 것(no-op)까지 확인. 신규
   이용권 등록(`insertMembership`)도 실제로 호출해 `gym_id`가 올바르게 채워지는 것과 매출
   기록(`recordSale`)까지 확인 후 테스트로 만든 행은 삭제.

**2026-08-15에 이 카테고리로 발견/수정한 것들** (gymId를 받으면서 실제 쿼리에서 안 쓰거나, by-id
엔드포인트에 gym_id 필터가 아예 없던 경우):
- `StaffApiController` 대시보드/담당회원 — gymId 파라미터는 받으면서 SQL에서 실제로 안 씀(체크하는
  척만 하고 있었음) → `StaffMapper.xml`에 `user_gym` 조인 추가
- CRM 받은메시지함/공지사항 by-id 조회·수정·삭제(`CrmMessageMapper`, `CrmAnnouncementMapper`) —
  list 쿼리는 gym_id로 필터링하면서 by-id 쿼리엔 없었음(다른 지점 UUID를 알면 읽기/수정/삭제 가능)
- 공지·이벤트 일괄발송 대상 조회(`ConversationMapper.findMemberTargets/findTrainerTargets/countTarget`) —
  지점 구분 없이 전체 회원/트레이너 대상이었음. 이건 read-leak이 아니라 **쓰기 경로**라 더 심각 —
  다른 지점 관리자가 공지를 보내면 전체 지점에 뿌려짐

**2026-08-25(2회차), 실제로 신규 지점코드를 발급해 로그인해보고 나서 위 `Setting`/`ProductPackage`
잔여 문제까지 마저 수정** — 1회차(위 항목)에서 "Setting은 스키마부터 다시 손봐야 하는 문제라 보류"로
남겨뒀었는데, 실사용 재현 결과 이 결정을 뒤집고 마저 고쳤다. 또한 1회차에서 손대지 않았던
`ProductPackageApiController`가 gymId 관련 코드가 아예 없어서 신규 지점에서도 기존 지점 상품이
그대로 보이는 걸 발견/수정함.
1. **`ProductPackageApiController`(상품 등록 관리의 실제 데이터, `product_package` 테이블)** —
   1회차 감사에서 `Product`(단순 이용권)만 확인하고 `ProductPackage`(이용권/PT/락커/운동복을
   조합하는 실제 "상품 등록" 기능)는 놓쳤던 컨트롤러. gymId 관련 코드가 전혀 없어 신규 지점에서도
   기존 지점 상품이 그대로 보였음 — 전 계층에 gymId 스코핑 추가. `MyBatisMemberService.addMembership`이
   패키지로 회원권을 등록할 때도 `productPackageService.findById(packageId)`를 gymId 없이 호출하고
   있어서, 다른 지점 상품 id를 알면 자기 회원에게 등록시킬 수 있는 구멍도 같이 막음.
2. **`gym_setting`(기본정보/공지) 하드코딩 `id=1` 조회 구조 자체를 gym_id 기준으로 교체** — PK `id`가
   `tinyint` 고정값(auto_increment 아님)이라 단순 WHERE절 추가로는 안 되고, `find`/`upsert`(INSERT
   ON DUPLICATE KEY UPDATE)/`updateOpenStatus`를 전부 `gym_id` 기준으로 재작성. 신규 지점의 첫
   저장(INSERT)에서 쓸 `id` 값은 `SELECT COALESCE(MAX(id),0)+1` 서브쿼리로 직접 계산(`gym_id`엔
   `UNIQUE KEY uq_gym_setting_gym`이 이미 있어 두 번째 저장부터는 정상적으로 UPDATE로 빠짐).
3. **`gym_holiday`/`gym_banner`도 컨트롤러·매퍼 전체 gymId 스코핑** — 추가로 `gym_holiday`에
   지점 구분 없는 전역 `UNIQUE KEY uq_holiday_date_type(holiday_date, type)`이 걸려있던 걸 발견 —
   설날/추석처럼 대부분 지점이 같은 날짜를 쓰는 휴일은 한 지점이 등록하면 다른 지점은 등록 자체가
   막히는 버그였음. `(gym_id, holiday_date, type)` 복합 유니크로 교체
   (`docs/sql/gym_holiday_unique_key_fix_20260825.sql`, 로컬 적용 완료 — 운영 DB는 별도 적용 필요).
4. **2차 비밀번호 최초 설정 UX** — `POST /api/auth/second-password`가 이미 설정된 2차 비밀번호를
   "바꾸는" 상황과 아직 없어서 "처음 만드는" 상황을 구분하지 않고 항상 1차(로그인) 비밀번호 재확인을
   요구했음. 최초 로그인 강제 온보딩(`/change-password-first`)에서 이미 1/2차를 함께 설정하긴 하지만,
   그 이후에도 사용자가 헷갈릴 수 있어 — 계정에 2차 비밀번호가 아직 없으면(`second_password_hash IS
   NULL`) 재확인 없이 바로 설정 가능하게, 이미 있으면 기존처럼 1차 비밀번호 재확인을 요구하도록 분기.
   `settings.html`도 이 상태에 따라 "설정"/"변경" 라벨과 현재 비밀번호 입력란 노출 여부를 동적으로
   바꾸도록 수정.
5. **검증**: LF01(기존 데이터 있음)과 완전히 새로 만든 지점(gym_setting/product_package/gym_holiday
   행이 하나도 없는 상태)의 실제 로그인 계정으로 상품 목록/설정 조회가 서로 분리되는 것, 신규 지점의
   설정 저장이 LF01 행을 건드리지 않는 것(별도 `id` 채번 확인), 같은 날짜의 휴일을 두 지점이 각자
   등록할 수 있는 것, 2차 비밀번호 없는 계정은 확인 없이 설정→있는 계정은 확인 요구로 바뀌는 것까지
   전부 실제 HTTP 호출로 확인 후 테스트 데이터 삭제·`admin` 비밀번호 원복함.

**여전히 미해결**: 없음 (위 5번 검증 시점 기준 `Setting`/`ProductPackage`까지 포함해 지점 스코핑
감사 항목 전부 해소). 향후 새 기능을 추가할 때 gymId 스코핑을 빠뜨리지 않는 것이 관건.

**⚠️ 위 로컬 코드 수정 전부가 운영 DB에는 아직 미적용 — 2026-08-25 실제 배포 서버에서
"Unknown column 'gym_id'" 500 에러로 재현/확인됨.** 이 시점까지 로컬에 적용한 3개 마이그레이션
(`gym_id_backfill_20260820.sql` → `..._fixup_20260825.sql` → `gym_holiday_unique_key_fix_20260825.sql`)을
순서 맞춰 하나로 합치고, 운영 DB가 이미 일부 테이블(예: `product`)에 별도 경로로 gym_id를
갖고 있을 가능성까지 고려해 전체를 재실행 안전(idempotent)하게 다시 작성한 것이
`docs/sql/PROD_DEPLOY_gym_scoping_20260825.sql`이다 — **운영 반영 시 개별 파일 3개가 아니라
이 파일 하나만 실행하면 됨.** 실제 운영 DB 백업(`all_backup_260823.sql`, 워크스페이스 루트)을
복원한 스크래치 DB에 두 번 연속 실행해 완전히 검증 완료(에러 없음, 재실행해도 중복 적용 없음).
운영 DB 실제 적용은 아직 하지 않음 — 백업 먼저 뜨고 트래픽 적은 시간대에 실행할 것.

### 3-1. 트레이너 지정 방식이 두 갈래로 나뉘어 있음
`user_profiles.trainer_id`(정상 동작)와 `crm_member_assignments`(중복 시스템, 죽은 코드에 가까움 + 실사용 시
항상 실패)가 공존한다. 2026-07-26에 `docs/trainer-assignment-permissions-review.md`로 코드 기준 전수 검토함.

### 3-1-1. 트레이너 등록 — 이름+전화번호 검색 → 회원 드롭박스 선택으로 교체 (2026-08-25)
**원인**: `StaffMapper.findAppUserByNameAndPhone`이 `up.name = ? AND up.contact = ?` **완전 일치**로만
찾았다. 관리자가 입력한 전화번호가 저장값과 공백/하이픈 등 포맷이 조금만 달라도(또는 이름에
공백 차이가 있어도) 실제로는 이 지점에 승인된 회원인데 "해당 이름/전화번호로 가입된 앱 사용자를
찾을 수 없습니다"가 떴다 — 어떤 값이 왜 안 맞는지 관리자가 알 방법도 없었음.
**수정**: 완전 일치 검색을 없애고, 이름 일부로 검색해 **이 지점에 승인된**(`user_gym.status='APPROVED'`)
회원만 후보로 보여주는 드롭박스로 교체:
- `GET /api/staff/member-candidates?keyword=` — 이름 LIKE 검색, 이미 TRAINER/ADMIN인 계정은 제외,
  최대 20건. 결과에 이름+전화번호를 함께 내려줘 화면에서 바로 구분 가능.
- `POST /api/staff`(트레이너 등록)가 더 이상 `{name, phone}`이 아니라 드롭박스에서 고른
  `{memberId, hireDate, workStatus, resignationDate}`을 받는다 — 이름/전화번호를 다시 타이핑할 일
  자체가 없어져 포맷 불일치로 인한 오탐이 구조적으로 불가능해짐. 선택된 `memberId`는
  `findMemberCandidateById`로 서버측에서 다시 한번 "이 지점 승인 회원"인지 확인(위조 방지).
- **입사일/근무상태/퇴사일 신설** — 기존엔 "입사일"이 앱 회원가입일(`users.created_at`)을 그대로
  보여준 것이었고 실제 근무 여부를 나타내는 값이 전혀 없었다. `crm_users`(지점별 트레이너 CRM
  계정)에 `hire_date DATE`/`work_status ENUM('ACTIVE','LEAVE','RESIGNED')
  DEFAULT 'ACTIVE'`/`resignation_date DATE`를 추가(`docs/sql/crm_user_trainer_employment_20260825.sql`,
  로컬 적용 완료·운영 미적용)하고 트레이너 등록/수정 화면에서 입사일(날짜)·근무상태(재직/휴직/퇴사
  드롭박스)·퇴사일(근무상태가 퇴사일 때만 노출, 필수)을 입력받도록 함. `StaffMapper.staffSelect`가
  더 이상 `DATE(u.created_at)`을 입사일로 계산하지 않고 `crm_users`를 LEFT JOIN해서 실제 값을 읽음
  — 이 마이그레이션 이전에 만들어진 기존 트레이너는 `crm_users`에 해당 값이 없어 목록에서
  입사일 `-`/근무상태 "재직"(기본값 폴백)으로 보이는 게 정상.
- 실제 로컬 DB의 승인 회원(jisoo_kim, LF01)으로 이름 검색 → 드롭박스 선택 → 입사일/근무상태
  입력 → 트레이너 승격까지, 그리고 근무상태를 휴직→퇴사(퇴사일 없이 시도 시 거부 확인)로 바꾸는
  수정까지 전부 실제 HTTP 호출로 검증. LF02 계정으로 같은 이름을 검색하면 결과가 0건인 것(지점
  스코핑 유지)까지 확인 후 테스트 데이터는 원상 복구함.

### 3-1-2. 재등록 관리 → "만료 및 예정 회원 관리"로 개편, 상태 변경 제거 + 메모 스택화 (2026-08-25)
- **사이드바**: `이용권/PT`와 `재등록 관리` 순서를 바꿔 `회원 관리 → 만료 및 예정 회원 관리 →
  이용권/PT` 순으로 변경(`fragments/sidebar.html`). 라우트/권한 카테고리 키는 그대로 `reregistration`
  (URL도 `/reregistration` 그대로) — 표시 라벨만 "만료 및 예정 회원 관리"로 변경(`settings.html`의
  2차 비밀번호 잠금 카테고리 목록 라벨도 함께 갱신).
- **상태(워크플로) 삭제**: `crm_re_registration.status`(pending/in_progress/success/failed/hold)를
  관리자가 직접 바꾸던 "상태 변경" 드롭박스와 목록 상단 상태 필터를 화면에서 제거하고, 관련
  API(`PATCH /api/reregistration/{id}/status`)와 서비스/매퍼 메서드를 전부 삭제함. 목록의 "상태"
  컬럼은 원래 이 워크플로 상태가 아니라 **회원권 만료 상태**(만료/만료예정/유효, `expiryBadge()`가
  계산)를 보여주고 있었던 것이라 그대로 남기고 헤더만 "만료상태"로 명확히 함(이 페이지가 이제
  만료일 기준 관리 화면이 됐으니 혼동 소지 없앰). `status` 컬럼 자체와 `autoClassify()`의 중복 방지
  로직(`existsByMemberAndReason`이 `status NOT IN ('success','failed')`로 체크)은 DB/백엔드에
  그대로 둠 — 변경 수단이 없어져 항상 `pending`으로 남지만, 그래도 같은 회원을 중복 생성하지
  않는 용도로는 계속 정상 동작함.
- **메모 스택화**: 기존엔 `crm_re_registration.memo` 컬럼 하나에 계속 덮어쓰는 방식(`PATCH
  /api/reregistration/{id}/memo`)이라 이전 상담 이력이 사라졌다. 회원 메모(`crm_member_notes`)와
  동일한 패턴으로 `crm_reregistration_notes` 테이블을 신설(`docs/sql/
  crm_reregistration_notes_20260825.sql`, 로컬 적용 완료·운영 미적용)하고 `GET/POST
  /api/reregistration/{id}/notes`로 시간순(최신순) 스택 조회/추가하도록 교체. "메모보기" 버튼과
  모달은 그대로 남기되(요청대로), 모달 내용을 상태 변경 드롭박스 없이 메모 목록+입력창만 있는
  형태로 바꿈. 기존 `memo` 컬럼은 로컬에 데이터가 없어 마이그레이션 없이 그대로 방치(사용 안 함).
- 컴파일 + 기존 테스트(`MyBatisReRegistrationServiceTest`, updateStatus 테스트를 addNote/findNotes
  테스트로 교체) 통과 확인. 라이브 인증 검증은 이번엔 생략(비로그인 상태로 각 페이지가 302로 정상
  리다이렉트되는 것 — 즉 템플릿 파싱 에러가 없는 것만 확인) — 실제 CRUD 동작은 코드 리뷰로 검증.

### 3-1-3. 엑셀 회원 일괄등록 — 이용종료일 공란 = 이미 만료된 회원 (2026-08-25)
타사 CRM 이관 엑셀(`MyBatisMemberImportService.importMembership`)에서 "이용종료일"(I열,
인덱스 8) 셀이 비어있는 행은 원본 CRM에서 이용권 만료일을 따로 안 남기는 관행 때문이며, "만료일이
없는 회원"이 아니라 **이미 만료된 회원**을 뜻한다. 기존엔 이 경우 이용권 등록 자체를 건너뛰어서
관리자 화면엔 그냥 이용권이 없는 것처럼("-") 보였다.
- `membership.end_date`는 DB에 `NOT NULL` 제약이 있어 실제로 비워둘 수는 없다 — 임의의 미래
  종료일을 추정하는 대신 `LocalDate.now().minusDays(1)`(항상 오늘 이전)을 넣어, 화면의 만료
  판정 로직(`expiryInfo()`류의 `diffDays < 0` 분기)이 시작일 값과 무관하게 무조건 "만료"로
  표시하도록 함. `status` 컬럼은 건드리지 않음(원래 null=정상/TRANSFERRED만 쓰는 용도라 새 값을
  추가하지 않고 기존 만료 판정 방식에 그대로 올라타는 쪽을 선택).
- PT 타입은 기존 로직(종료일 대신 횟수로 관리, 종료일 공란 시 무기한 처리) 그대로 유지 — 이번
  변경은 MEMBERSHIP/GROUP 등 비-PT 타입에만 적용됨.
- 등록 결과 메시지에 "(이용종료일 미기재 — 이미 만료된 회원으로 분류)"를 덧붙여 관리자가 왜
  만료로 등록됐는지 알 수 있게 함.
- `MyBatisMemberImportServiceTest`(신규) — 비-PT 종료일 공란 시 만료 처리되는지, PT는 영향받지
  않는지 검증(인메모리 XSSFWorkbook으로 실제 `importExcel()` 경로를 태움). `./gradlew test` 통과.

### 3-1-4. 쪽지함 — 3개의 병렬/단절 구현 정리 → 회원<->헬스장(관리자) 쪽지 신규 연결 (2026-08-26)
설계 검토 결과 쪽지 관련 코드가 서로 연결 안 된 3갈래로 존재했음: ① `message`/`message_recipient`
(죽은 코드 + 실제 테이블과 스키마 불일치, 삭제함 — `docs/sql/drop_legacy_message_tables_20260826.sql`),
② `crm_messages`/`/inbox`(CRM 내부 쪽지함, 완성도는 높았지만 앱과 전혀 연결 안 돼 0건), ③
`message_conversation`/`chat_message`(회원<->**트레이너** 1:1 쪽지, 유일하게 실제 동작하지만 발신자가
"헬스장"이 아니라 특정 트레이너 개인 — 이건 완전 별개 기능이라 이번 작업에서 건드리지 않음).
- **②를 앱과 연결**: `crm_messages`를 회원<->헬스장 쪽지의 실제 저장소로 채택. 헬스장 "계정"을
  `users`에 별도로 만들지 않음 — `crm_messages.sender_id`/`receiver_id`가 애초에 FK 없는 varchar라
  (③의 `message_conversation`/`chat_message`와 달리 `users.user_id` FK 제약이 없음) 필요 없었고,
  발신자가 admin인 메시지는 표시할 때 `gym.name`(회원의 `user_gym` 소속 지점)을 그때그때 붙이는
  방식으로 충분함. 회원이 보낼 때는 특정 관리자가 아니라 지점 전체에 보내는 것이므로
  `receiver_id='GYM'` 고정 문자열 사용(lof-backend `GymMessageMapper` 참고).
- **회원 상세 "쪽지" 탭 신설** (`members.html`, `dpane-msg`) — `GET/POST /api/members/{id}/messages`
  (`MemberApiController`, `CrmMessageMapper.findThreadWithMember`/`markMemberMessagesRead` 신규).
  관리자↔이 회원 간 전체 대화를 시간순 채팅 버블로 표시, 조회 시 회원이 보낸 메시지를 자동 읽음
  처리. 기존 `/inbox`(원포인트 ID 직접 입력) 대신 이미 회원이 선택된 상세 화면에서 바로 보내는
  구조라 UX가 훨씬 자연스러움 — `/inbox` 자체는 건드리지 않음(직원 간 내부 쪽지 용도로 계속 사용).
- **앱 쪽 연결**은 lof-backend `GET/POST /api/gym-messages` + lof-front `GymMessageDetailPage`가
  담당 — 자세한 내용은 두 리포의 CLAUDE.md 참고.
- **`staff.html` 트레이너 관리영역에 "쪽지내역보기" 추가** (③에 대한 관리자 오버사이트) — 트레이너
  CRM 대시보드 모달(`openDashboard`)에 `GET /api/staff/{id}/messages`
  (`ConversationMapper.findMessagesByTrainer`, 읽기전용) 섹션을 추가해, 그 트레이너가 회원들과
  주고받은 `chat_message` 전체를 관리자가 확인할 수 있게 함. `message_conversation`엔 `gym_id`가
  없어 이 테이블 자체로는 지점 스코핑이 안 되는데, `staffMapper.findById(id, gymId)`로 "이 id가
  실제 이 지점 소속 트레이너인가"부터 먼저 확인해 우회함.
- 검증: 컴파일 + 기존 테스트 통과, lof-backend를 통해 실제 JWT로 양방향 메시지 왕복(관리자→회원
  DB 직접 삽입 → `GET /api/gym-messages`로 확인 → `POST /api/gym-messages`로 회원 답장 → 동일 SQL로
  두 메시지 모두 시간순 확인) 및 `findMessagesByTrainer` 쿼리를 실제 대화 데이터로 확인, 트레이너
  회원 자유텍스트 발신 차단(③, 아래 3-1-5)까지 전부 실제 호출로 검증 후 테스트 데이터 삭제.

### 3-1-5. 회원<->트레이너 쪽지, 자유 텍스트는 트레이너→회원 단방향으로 제한 (2026-08-26)
3-1-4(회원<->헬스장 쪽지) 도입과 함께 결정된 사항 — `message_conversation`/`chat_message`(③, 회원
<->트레이너 1:1)에서 회원이 직접 텍스트를 입력해 트레이너에게 보내는 것을 막았다. 회원이 트레이너에게
먼저 말을 거는 경로는 원포인트 신청/피드백 요청 등 지정된 액션(lof-backend
`sendOnepointNotification`/`sendFeedbackNotification`)뿐이고, 자유 텍스트는 트레이너만 보낼 수 있다.
실제 차단은 lof-backend `MessageService.sendMessage()`에서 처리(자세한 내용은 lof-backend
CLAUDE.md 참고) — lof-admin 쪽은 이 채널에 쓰기 기능이 없어 영향 없음.

### 3-1-6. 헬스장 가입 승인(`gym-requests.html`) "승인됨" 카운터 = 실제 앱가입자만 (2026-08-26)
`user_gym.status='APPROVED'`인 행에는 두 종류가 섞여 있음: ① 회원이 앱에서 자율적으로 가입 신청해서
관리자가 승인한 진짜 앱 사용자, ② 엑셀 일괄등록 등 CRM 쪽 경로로 만들어져 `user_gym`엔 기본값
APPROVED로 들어가지만 실제로 앱에 로그인해본 적 없는(=`user_auth`에 행이 없는) 회원. 요약 카드
"승인됨"이 이 둘을 합쳐서 보여주고 있었는데, 실제 앱가입자만 세도록 변경.
- `GymJoinRequestMapper.countApprovedAppUsers` — `user_gym.status='APPROVED'` AND
  `EXISTS (SELECT 1 FROM user_auth WHERE user_auth.user_id = user_gym.user_id)`.
- 새 전용 엔드포인트 `GET /api/gym-join-requests/approved-app-count`로 노출하고 `gym-requests.html`의
  "승인됨" 요약 카드만 이걸 쓰도록 변경(카드 라벨도 "승인됨 (앱가입)"으로 명확히 함).
- **의도적으로 목록/페이징(`count`/`findAll`, status=APPROVED 필터)은 건드리지 않음** — 요청 범위가
  "카운터"였고, 목록까지 같이 필터링하면 관리자가 CRM 등록 회원의 승인 상태를 조회/관리할 방법이
  없어짐. 그 결과 요약 카드 숫자(앱가입자만)와 목록에서 APPROVED로 필터링했을 때 나오는 행 수(전체)가
  다를 수 있음 — 의도된 차이이며 버그 아님.
- 검증: 로컬 데이터로 실제 값 확인(`user_gym` APPROVED 6건 중 `user_auth` 있는 건 2건) → 새
  엔드포인트가 정확히 2를 반환하는 것까지 실제 HTTP 호출로 확인(관리자 비밀번호는 건드리지 않고
  로컬 JWT 시크릿으로 직접 서명한 토큰 사용).

### 3-1-7. 회원관리 목록에 성별 컬럼 추가 (2026-08-26)
`members.html` 회원 목록 테이블의 연락처↔가입일 사이에 "성별" 컬럼 추가. 백엔드 변경 없음 —
`/api/members` 응답에 `gender`가 이미 내려오고 있었고(`up.gender`, "남자"/"여자" 원본값), 테이블
렌더링(`renderTable`)에서만 라벨 매핑("남자"→"남성" 등) 후 표시.

### 3-1-8. 출석 관리 — "출석 현황" 탭 단순화(오늘 고정), 일별/주간/월별은 "회원별 현황"으로 이동 (2026-08-26)
"출석 현황" 탭에 있던 기간 탭(일별/주간/월별)과 날짜 선택 UI(주간 달력/월 네비게이션)를 완전히
제거하고, 항상 **오늘** 출석자 리스트만 보여주도록 단순화. 대신 그 기간 선택 기능 자체는
"회원별 현황" 탭으로 옮겨서, 이제 회원별 집계(출석횟수/이행률/마지막출석)를 일별/주간/월별
단위로 조회할 수 있게 됨(기존엔 월별 고정이었음).
- `attendance.html`: 상태 변수(`msCurrentPeriod`/`msSelectedDate`/`msWeekOffset`/`msMonthOffset`/
  `msWeekCountMap`)와 주간달력·월네비 마크업/함수(`setMemberPeriod`/`renderMemberWeekGrid`/
  `moveMemberWeek`/`moveMemberMonth` 등)를 패널1→패널2로 통째로 이동, id에 `ms` 접두어 부여해 충돌
  방지. 이행률 기준 회차도 기간에 따라 동적으로 바뀜(일별 1회/주간 7회/월별 30회 기준).
- `AttendanceMapper.memberMonthlyStats(yearMonth)`를 `memberPeriodStats(date, period)`로 교체 —
  `findAll`의 `periodFilter`(daily/weekly/monthly 날짜범위 계산)와 동일한 로직을 LEFT JOIN
  attendance의 ON 조건에 적용(`periodFilterA`, `a.` 접두 버전). `GET /api/attendance/member-stats`도
  `yearMonth` 파라미터 대신 `date`+`period`를 받도록 계약 변경(다른 소비처 없어 하위호환 불필요).
- `/api/attendance` 자체(패널1이 쓰는 목록 API)와 `periodFilter`는 변경 없음 — 패널1은 이제 항상
  `period=daily`, `date=오늘`로만 호출.
- 검증: 로컬 DB에 오늘 날짜 출석 1건을 임시로 넣어 daily/weekly/monthly 세 파라미터 조합 모두 실제
  HTTP 호출로 attendCount가 올바르게 집계되는 것 확인 후 삭제.

### 3-1-9. 대시보드 KPI 패널 → 상세 페이지 바로가기 링크 (2026-08-26)
`dashboard.html`의 KPI 카드/위젯에 각 지표를 자세히 볼 수 있는 페이지로 이동하는 `.kpi-card-link`
링크 추가. 백엔드 변경 없음(순수 템플릿).
- 전체 회원 수 → `/members`, 신규 회원(이번달) → `/members`(기존에 이미 있던 링크, 변경 없음)
- 만료예정 회원 → `/reregistration`("만료 및 예정 회원 관리"), 정지 회원 → `/reregistration`
  (같은 페이지로 연결 — 요청대로)
- 루틴 이행률 → `/attendance`("루틴/출석" 페이지)
- 피드백 대기 → 기존엔 `/feedback`(사실 "구독권/티켓 관리" 페이지라 이름과 안 맞았음)로 잘못
  연결돼 있던 것을 `/staff`("트레이너 관리")로 수정
- 실 어플사용 회원 → 요청대로 링크 보류(추가 안 함)
- 검증: 로컬 JWT로 인증된 상태에서 `/dashboard`를 실제로 렌더링해 6개 링크의 href가 모두 의도한
  경로로 나오는 것 확인.

### 3-1-10. 대시보드 "유효 회원" KPI 카드 신설 (2026-08-26)
"만료예정 회원"과 "정지 회원" 사이에 "유효 회원" 카드 추가, `/members`로 링크.
- **정의**: `membership` 테이블에 헬스장 이용권/라커이용권/운동복이용권(`type` = MEMBERSHIP/GROUP/
  PT/LOCKER/ITEM 전체 — 이 5개 타입이 곧 "헬스장 이용권+라커+운동복"이라 타입 필터가 따로 필요
  없음) 중 하나라도 `status IS NULL`(양도되지 않음) AND `end_date >= 오늘`인 게 있으면 유효회원.
- `DashboardMapper.memberStats`(기존 전체/정지 회원 수를 함께 계산하던 쿼리)에 `valid` 컬럼을
  상관 서브쿼리(`EXISTS`)로 추가 — 별도 엔드포인트 없이 기존 `/api/dashboard/members` 응답에
  얹었음(만료예정 회원과 달리 기간 선택 드롭다운이 없는 "지금 이 순간" 스냅샷이라 이 쪽이 자연스러움).
- 검증: 로컬 회원(`jisoo_kim`, PT 이용권 1건 2026-12-31 만료)으로 `valid:1` 확인 → 그 이용권의
  `end_date`를 임시로 과거로 바꿔 `valid:0`으로 바뀌는 것까지 실제 HTTP 호출로 확인 후 원상복구.

### 3-1-11. 회원관리 페이지 상단 집계 패널 신설 (2026-08-26)
`members.html` 상단(헤더 바로 아래, 검색바 위)에 전체회원/유효회원/만료회원/만료예정회원 4개
카드 추가 — 필터와 연동되지 않는 순수 표시용 스냅샷(대시보드의 2x2 요약카드 패턴과 동일한
자체 CSS, 클릭 인터랙션 없음).
- **유효/만료 정의는 대시보드 "유효 회원"(3-1-10)과 동일**: `membership` 전 타입(MEMBERSHIP/GROUP/
  PT/LOCKER/ITEM) 중 `status IS NULL AND end_date >= 오늘`인 게 하나라도 있으면 유효, 없으면 만료 —
  즉 **전체 = 유효 + 만료로 정확히 나뉜다**(상호 배타).
- **만료예정**은 유효회원의 부분집합(만료일이 오늘~+30일 이내) — 대시보드의 `countExpiringMemberships`
  로직과 같은 30일 기준을 그대로 씀(별도 기간 선택 없이 고정).
- **모집단은 이 페이지의 목록/전체건수(`MemberMapper.count`/`findAll`)와 동일하게 `role IN
  (MEMBER,TRAINER)`** — 대시보드(`role='MEMBER'`만)와는 모집단이 달라 숫자가 서로 다를 수 있음
  (의도된 차이 — 이 페이지의 "전체"는 이 페이지 목록의 전체 건수와 일치해야 하므로).
- `MemberMapper.summaryCounts(gymId)` 신규(단일 쿼리, 회원별 EXISTS/NOT EXISTS 합산이라
  DISTINCT 문제 없음) → `GET /api/members/summary`(`MemberApiController`) → `loadSummary()`.
- **부수 수정**: 같은 김에 `countExpiringMemberships`(대시보드가 쓰는 기존 쿼리)의
  `COUNT(*)`를 `COUNT(DISTINCT ms.user_id)`로 수정 — 원래는 한 회원이 이용권 여러 개(예: 이용권+
  라커)를 동시에 만료 앞두고 있으면 그 회원을 중복 카운트하던 잠재 버그였음. 이 페이지의 새
  "만료예정" 로직과 개념을 통일하는 김에 같이 바로잡음(대시보드 쪽 표시값도 이제 정확한 헤드카운트).
- 검증: `/api/members/summary` 실호출로 `total=2, valid=1, expired=1, expiring=0`이 로컬 DB의
  실제 회원 구성(회원 1명 유효 + 트레이너 1명 이용권 없음)과 정확히 일치하는 것, `valid+expired=
  total`인 것까지 확인.

### 3-1-12. 사이드바 "회원" 카테고리 4개 페이지에 엑셀 내보내기 추가 (2026-08-26)
회원관리(`members.html`)엔 이미 있던 "엑셀 내보내기"(`exportMembers()`→`GET /api/members/export`)를
같은 사이드바 카테고리의 나머지 3개 페이지에도 동일한 패턴으로 추가: 헤더 버튼 클릭 →
`window.location.href`로 새 export 엔드포인트 이동(화면의 현재 필터값을 쿼리파라미터로 그대로 전달,
페이지네이션 없이 최대 10만건) → 서버가 XSSFWorkbook으로 즉석 생성해 스트리밍.
- **만료 및 예정 회원 관리** — `GET /api/reregistration/export`(`ReRegistrationApiController`),
  현재 만료상태/기간 필터 반영. 컬럼: 회원명/전화번호/만료상태/만료일/등록상품/구독권등급.
  만료상태는 화면 JS `expiryInfo()`와 동일한 규칙(만료일 없음 또는 경과=만료, 30일 이내=만료예정,
  그 외=유효)을 서버에도 `expiryLabel()`로 동일하게 구현(회원관리 집계 패널·대시보드 "유효
  회원"과 컨셉은 같지만 계산 위치가 각각 달라 로직 자체는 파일별로 별도 구현돼 있음 — 기준을
  바꿀 일이 생기면 세 곳: `MemberMapper.summaryCounts`/`DashboardMapper.memberStats`/이 클래스의
  `expiryLabel` 모두 확인 필요).
- **이용권/PT**(`/pt`) — `GET /api/pt/export`(`PtApiController`), `lowStockFilter` 체크박스 상태
  반영. 컬럼: 회원명/전화번호/등급/담당트레이너/구매PT/서비스PT/PT잔여합계.
- **헬스장 가입 승인** — `GET /api/gym-join-requests/export`(`GymJoinRequestApiController`),
  현재 상태(승인대기/승인됨/거절됨/전체) 필터 반영. 컬럼: 회원명/전화번호/지점명/상태/요청일시.
- 검증: 4개 엔드포인트(회원관리는 기존) 중 신규 3개를 실제 HTTP 호출로 받아 유효한 OOXML(xlsx)
  파일인 것과 헤더/실데이터(PT 회원 "김지수"/"이현우", 가입승인 "LINK_Fit 본점"/"승인됨" 등)가
  올바르게 들어있는 것 확인 후 임시 파일 삭제.

### 3-1-13. 엑셀 회원 일괄등록 — 가입일 공란 처리 + "만료" 표기 개선 (2026-08-26)
3-1-3(이용종료일 공란=이미 만료)의 후속 보완. 두 가지를 고쳤다:
1. **가입일**: 엑셀엔 애초에 가입일 컬럼이 없는데, `members.html`의 "가입일"은 `DATE(u.created_at)`
   라 이관 작업을 실행한 "오늘"이 무조건 가입일처럼 표시되고 있었다(실제 가입일을 모르는 채로
   오늘 가입한 것처럼 왜곡). `user_profiles.join_date_unknown`(신규 컬럼,
   `docs/sql/user_profiles_join_date_unknown_20260826.sql`) 플래그를 추가해 `MyBatisMemberImportService`가
   새 회원을 만들 때만 1로 설정 — `MemberMapper.memberSelect`의 `join_date`가 이 경우 `NULL`을
   반환해 화면엔 공란("-")으로 표시됨. 수동 "회원 등록"(`MyBatisMemberService.save`)은 `Member`
   객체를 새로 만들 때 이 필드를 안 건드리므로 기본값 `false`가 유지되어 기존처럼 오늘 날짜가 정상
   표시됨(같은 `insertProfile` 매퍼를 공유하지만 호출부별로 값이 달라 영향 없음).
2. **"만료" 표기**: 3-1-3에서 "status 컬럼은 안 건드린다"고 했던 결정을 **번복** — 이용종료일
   미기재로 만든 행에 `status='EXPIRED_UNKNOWN'`을 부여하도록 바꿨다. 이 값은 TRANSFERRED처럼
   `status IS NULL` 조건(유효 이용권 판정에 코드베이스 전역에서 쓰이는 필터)에서 자동으로
   제외되므로, `MemberMapper.memberSelect`의 `membership_end` 서브쿼리가 이 행을 안 잡고
   `NULL`을 반환 → `members.html`의 "회원권만료일(잔여일)" 컬럼이 기존 `-` 대신 `(만료)`를
   표시하도록 폴백 문구 변경. 부수효과로 "이용중인상품(가격)"도 함께 `-`로 빠지는데(같은 서브쿼리
   패턴), 이건 "이 회원은 현재 추적 중인 유효 이용권이 없다"는 의미상 올바른 결과라 별도 처리
   안 함. 회원상세의 이용권 목록 탭에선 이 행이 `status !== 'TRANSFERRED'`라 평범한 구성요소로
   보이되(연장/양도/회수 버튼 정상 노출), 날짜 옆에 기존 로직(`ms.endDate < today`)이 그대로
   "(만료)"를 붙여줘 이미 일관돼 있었음.
   **주의**: `ReRegistrationMapper.xml`의 `membership_end`(`me` 서브쿼리, "만료 및 예정 회원 관리"
   페이지가 씀)는 `status IS NULL` 필터가 없어 이 변경의 영향을 안 받는다 — 그 페이지에서도
   이 행을 "이용권 없음"으로 취급하고 싶다면 그 서브쿼리에도 같은 필터를 추가해야 함(이번 요청
   범위 밖이라 건드리지 않음).
- `MyBatisMemberImportServiceTest`에 검증 추가: `status=='EXPIRED_UNKNOWN'`, `Member.joinDateUnknown
  ==true`.
- 검증: 실제 xlsx(openpyxl로 생성)를 `POST /api/members/import`로 업로드 → `GET /api/members`
  응답에서 `joinDate:null`, `membershipEnd:null` 확인, `GET /api/members/summary`에서 이 회원이
  `expired`로 집계되고 `valid`엔 안 잡히는 것까지 확인 후 테스트 데이터 전부 삭제.

### 3-1-14. 회원관리 목록 기본 정렬 — 유효회원 우선 + 이름 가나다순 (2026-08-27)
`members.html`의 회원 목록(`/api/members`, 필터 없는 최초 조회 포함)의 기본 정렬을
`ORDER BY u.created_at DESC`(최근 등록순)에서 **1순위 유효회원 우선, 2순위 이름 가나다순**으로
변경. 유효회원 판정은 3-1-10/3-1-13과 동일한 기준(`membership` 아무 타입이나 `status IS NULL
AND end_date >= CURDATE()`인 게 하나라도 있으면 유효) — `EXISTS(...)`를 정렬 키로 그대로 사용.
Hangul 완성형 음절은 utf8mb4 콜레이션에서 코드포인트 순서가 이미 가나다 순서와 일치해서
`up.name ASC`만으로 충분(별도 COLLATE 불필요).
- 검증: 이름이 다른 4명(유효 2명 "가영"/"라희", 무효 2명 "나리"/"다현")을 임시로 만들어
  `GET /api/members` 실호출로 `가영, 김지수, 라희, 나리, 다현, 이현우` 순서(유효자 먼저 가나다순,
  그다음 무효자 가나다순)가 정확히 나오는 것 확인 후 테스트 데이터 삭제.

### 3-1-15. "만료 및 예정 회원 관리"에서 회원 행 클릭 시 회원관리 상세모달 재사용 (2026-08-27)
`reregistration.html`의 표 행을 클릭하면 `members.html`의 회원 상세정보 모달(기본정보/이용권/
티켓/담당트레이너/메모/쪽지 탭)을 그대로 열 수 있게 함. 모달을 통째로 복제하지 않고,
`/members?openId=<userId>`로 이동시켜서 `members.html`이 로드되자마자 `openDetailModal(openId)`를
자동 호출하도록 했음(쿼리파라미터 하나 읽는 코드 몇 줄 추가가 전부 — 향후 상세모달이 바뀌어도
한 곳만 유지하면 됨).
- `reregistration.html`: `<tr>`에 `onclick="openMemberDetail(r.memberId)"` 추가(행 전체 클릭
  가능, `cursor:pointer`). 기존 "메모보기" 버튼(재등록 메모 전용, 회원 상세와는 다른 모달)은
  `event.stopPropagation()`을 추가해 행 클릭과 겹치지 않게 함.
- `members.html`: 초기화 스크립트 맨 끝에 `URLSearchParams`로 `openId` 쿼리파라미터를 읽어
  있으면 `openDetailModal(openId)`를 호출하는 3줄 추가. 다른 페이지에서도 같은 방식으로
  재사용 가능(예: 다른 목록 페이지에서도 회원 상세를 보여주고 싶으면 `/members?openId=`로
  보내기만 하면 됨).
- 검증: `/members?openId=jisoo_kim` 렌더링 결과에 해당 스크립트가 포함된 것, `/api/members/
  jisoo_kim`이 정상 응답하는 것, `reregistration.html`에 `openMemberDetail` 함수가 정상
  렌더링되는 것을 각각 실제 HTTP 응답으로 확인(브라우저 클릭 자체는 headless 환경이라 직접
  테스트 못 함 — 각 구성요소가 올바르게 연결되는지로 대신 검증).
- **(수정, 2026-08-27, 3-1-18 참고)** 위 방식은 실제로는 `/members`로 풀 페이지 이동이라 URL이
  바뀌고 사이드바도 "회원관리"로 바뀌어버려 "만료 및 예정 회원 관리 화면 위에서 바로 상세를
  본다"는 느낌이 아니었음 — iframe 모달 방식으로 교체함.

### 3-1-18. "만료 및 예정 회원 관리" — 페이지 이동 없이 회원 상세모달을 iframe으로 표시 (2026-08-27)
3-1-15에서 만든 `/members?openId=` 풀 페이지 이동 방식은 실제로 "전체 회원관리 페이지로 넘어간"
것처럼 보여서(주소창/사이드바가 바뀜), 요청에 따라 페이지 이동 없이 현재 화면 위에 상세모달만
뜨도록 iframe 방식으로 교체. `members.html`의 상세모달(기본정보/이용권/티켓/담당트레이너/메모/
쪽지)을 그대로 재사용하고, **모달 자체를 복제하지 않음**(피드백 기능이 화면마다 다른 구현을
타다가 어긋났던 사례가 있어, 같은 실수를 반복하지 않기 위해 의도적으로 복제 대신 재사용 방식을
선택).
- `members.html`: `?embed=1` 쿼리파라미터를 새로 지원. embed=1이면 사이드바/헤더/집계패널/
  검색바/목록(즉 `<main>` 전체와 `aside.sidebar`)을 숨기고 `body` 배경을 투명하게 만든 뒤
  목록 관련 초기 로드(`loadTrainerList`/`loadMembers`/`loadSummary`)를 건너뛰어 불필요한 API
  호출도 없앰. `openId`가 있으면 기존과 동일하게 상세모달을 자동으로 염 — 모달 자체(HTML/JS)는
  전혀 안 건드림. `closeDetailModal()`에서 embed 모드일 때 `window.parent.postMessage(
  'memberDetailModalClosed', origin)`으로 부모 창에 닫힘을 알림.
- `reregistration.html`: 화면 전체를 덮는 `#memberDetailFrameWrap`(`position:fixed;inset:0`)
  안에 `<iframe id="memberDetailFrame">`을 추가. `openMemberDetail(memberId)`가 더 이상
  `location.href`로 이동하지 않고 iframe의 `src`를 `/members?openId=<id>&embed=1`로 설정하고
  래퍼를 보여주기만 함 — 현재 페이지 URL/상태 그대로 유지됨. `message` 이벤트로 iframe이 보낸
  닫힘 신호를 받으면 래퍼를 숨기고 `src`를 `about:blank`로 리셋(다음에 열 때 상태 초기화),
  이용권/상태가 바뀌었을 수 있으니 `loadList()`/`loadSummary()`로 목록도 함께 새로고침.
- **`SecurityConfig.java` 변경 필요했음**: Spring Security 기본값이 `X-Frame-Options: DENY`라서
  iframe 자체가 브라우저에서 차단되는 걸 실제로 확인(`curl -D -`로 헤더 확인). `.headers(headers
  -> headers.frameOptions(frame -> frame.sameOrigin()))`로 same-origin 프레이밍만 허용하도록
  변경 — 외부 사이트의 클릭재킹은 여전히 차단되고, 같은 앱 안에서의 iframe 재사용만 허용됨.
- 검증: `/members?openId=...&embed=1` 응답 헤더에 `X-Frame-Options: SAMEORIGIN` 확인, embed=1일
  때/아닐 때 각각 렌더링 결과 확인(embed 아닐 때는 기존과 100% 동일 — diff로 확인), 전체
  테스트 스위트 통과 확인.
- **(수정, 2026-08-27)** 배포 후 실제로 클릭해보니 화면 변화 없이 이후 클릭만 안 먹는 버그
  발생 — headless Chrome을 직접 띄워(DevTools Protocol, `websocket-client`로 스크립트 제어)
  실제 클릭을 재현해서 원인을 확인함. 콘솔에 `ReferenceError: Cannot access 'detailMemberId'
  before initialization`이 찍혔는데, `let detailMemberId = null;` 선언이 `openDetailModal()`
  호출부(자동 openId 처리)보다 **아래**에 있었던 게 원인 — `let`은 `function` 선언과 달리
  호이스팅되어도 초기화되지 않아서, 선언 이전 시점에 참조하면 TDZ(Temporal Dead Zone)
  에러로 던져진다. 이 버그는 사실 3-1-15에서 `openId` 자동 열기를 처음 추가했을 때부터 있었던
  것인데, 그때는 curl/코드리뷰로만 검증하고 실제 브라우저로 클릭을 재현해본 적이 없어서
  발견되지 못했다(모달 자체는 `/members`에서 직접 진입할 땐 이미 페이지가 다 로드된 뒤라
  `let` 초기화가 끝나 있어서 문제가 없었고, `openId`로 "로드되자마자 자동으로 여는" 경로에서만
  터지는 버그였음). `let detailMemberId`/`let detailMemberData` 선언을 `openDetailModal()`
  자동 호출부보다 위로 옮겨서 해결.
- 이후 headless Chrome으로 실제 클릭→모달 표시(스크린샷으로 육안 확인)→X 버튼으로 닫기→
  postMessage로 부모 창에 알림→iframe이 `about:blank`로 리셋되고 목록이 그대로 남는 것까지
  전체 흐름을 실제로 재현해서 확인함(이번 세션부터는 이런 종류의 클릭 상호작용 버그를 다시
  코드리뷰만으로 넘기지 않기 위해, 이 환경에 Chrome.app이 있다는 걸 활용해 CDP로 직접
  검증하는 방법을 확립함).

### 3-1-19. "만료 및 예정 회원 관리" 요약 카드 — 대상자/등록완료/만료 → 대상자/예정자/만료 (2026-08-27)
기존 요약 카드는 "등록완료"(재등록 대상자 중 이미 갱신해서 `membership.end_date`가 오늘 이후인
사람)를 보여줬는데, 요청에 따라 목록 자체의 만료상태 배지(`expiryInfo()`: 만료예정/만료/유효,
`ReRegistrationMapper.expiryFilter`와 동일 기준 — 만료예정=0~30일 이내, 만료=만료일 경과 또는
이용권 이력 없음)와 맞춰 "예정자"(만료예정 인원)로 교체하고, "대상자"는 예정자+만료의 합으로
재정의(즉 "유효"한 사람은 대상자에서 제외됨 — 원래는 재등록 대상 전체 건수였음).
- `ReRegistrationMapper.summaryByMembership`: `completed`(end_date>=오늘) 대신 `expiring`(만료
  예정 기준, `DATEDIFF(end_date, CURDATE()) <= 30`)을 계산하도록 변경. `target`은 더 이상 SQL의
  `COUNT(*)`가 아니라 서비스 레이어(`MyBatisReRegistrationService.membershipSummary`)에서
  `expiring + expired`로 계산.
- `reregistration.html`: `sc-completed` 카드를 `sc-expiring`으로 교체(라벨 "등록완료"→"예정자",
  색상도 success→warning으로 — 목록의 "만료예정" 배지 색과 통일), `loadSummary()`가 `d.completed`
  대신 `d.expiring`을 읽도록 변경.
- 검증: 로컬에 만료(이용권 이력 없음)/예정(만료일 D+10)/유효(만료일 D+126) 회원 각 1명씩 임시로
  넣어서 `GET /api/reregistration/membership-summary` 실호출 → `{target:2, expiring:1, expired:1}`
  정확히 확인(유효 1명은 대상자에서 제외됨), 렌더링된 페이지에 새 라벨 반영 확인 후 테스트 데이터
  삭제. 전체 테스트 스위트 통과.

### 3-1-20. 정산 원장(settlement_ledger) — 카운터(현장 결제) 매출 캡처 신규 (2026-09-27)
헬스장별/플랫폼별 정산 시스템 설계("정산 로직 재설계")의 일부로,
lof-admin에서 발생하는 현장(카운터) 결제도 채널별 매출 통계용으로 `settlement_ledger`에 기록하도록
추가함. 조사 결과 **회원권/PT/락커/운동복(운동복=ITEM) 전 상품 유형이 `MyBatisMemberService.
addMembership()` → 내부 `recordSale()` 한 곳으로만 귀결**되는 것을 확인(라커 배정도
`MyBatisLockerService.assign()`이 `type="LOCKER"`로 설정해 이 흐름을 그대로 재사용 — 기존
CLAUDE.md 기록과 일치).
- `recordSale()`(실제 입금액 `paidAmount` 기준으로 `sale`/`crm_sales`에 이미 기록하던 지점)에
  `SettlementLedgerMapper.insertCounterSale()` 호출을 추가 — `channel='COUNTER'`,
  `recognized_at`을 결제 즉시 채워 넣는다(다른 채널은 TICKET 상품 유형에서 `PENDING_USAGE`로
  대기시키지만, 카운터는 헬스장이 이미 그 자리에서 직접 수금을 완료한 거래라 대기 개념 자체가 없음).
  **정산 배치 계산(lof-potal)에서는 COUNTER 채널을 계산 대상에서 제외**하도록 설계돼 있음(헬스장에게
  다시 정산할 필요가 없는 돈이므로) — 이 원장 행은 채널별 매출 리포트용으로만 쓰인다.
- `gym_id`는 로그인한 관리자의 소속 지점(`principal.getGymId()`, 이미 컨트롤러→서비스로
  관통되고 있던 파라미터)을 그대로 쓴다 — 다른 채널(IAP/웹결제)처럼 회원의 소속 지점을 역추적할
  필요가 없음(카운터 결제는 애초에 그 지점 직원이 자기 지점 것으로 직접 입력하는 거래).
- **`external_transaction_id`가 없는 문제**: 카운터 결제는 외부 결제대행사 거래ID가 없다(`sale`/
  `membership` 어디에도 영수증 번호 컬럼이 없음, `SaleMapper.xml`/`Sale.java` 확인). `channel`+
  `external_transaction_id`가 유니크 제약이라 대체 식별자가 필요해, 새로 생성된 `sale.id`(insert
  직후 `useGeneratedKeys`로 채워짐)를 `"COUNTER-" + sale.id"` 형태로 사용.
- `product_id`는 안정적인 SKU가 없는 경우가 많아 패키지로 등록된 경우만 `packageId`를 문자열로
  쓰고, 개별(단품) 등록은 `productType`(MEMBERSHIP/PT/LOCKER/ITEM)을 그대로 재사용한다 — COUNTER
  채널은 FIFO 매칭이나 가격 카탈로그 조회에 쓰이지 않아(정산 배치 대상 자체가 아님) 정밀한 SKU가
  필요 없다고 판단.
- 검증: `@SpringBootTest`로 `MyBatisMemberService.addMembership()`을 실제 로컬 DB에 대해 호출해
  `settlement_ledger`에 `channel='COUNTER', status='PAID', product_type='MEMBERSHIP',
  gross_amount=net_amount=50000, gym_id=1, recognized_at IS NOT NULL`인 행이 정확히 생기는 것
  확인(임시 테스트 클래스, 검증 후 삭제) — `sale`/`membership`/`crm_sales`/`settlement_ledger`
  4개 테이블 모두 테스트 데이터 삭제 완료. `./gradlew test` 전체 통과.

### 3-1-21. 지점별 "정산 내역"(`/settlement`) 조회 화면 신규 (2026-09-28)
본사(lof-potal)가 계산·지급하는 정산 배치(`settlement_batch`)를 지점 관리자가 열람만 할 수
있는 화면. 실제 계산/배치 생성/지급 처리는 전부 lof-potal이 담당 — 이 저장소는 조회 전용.
- `GET /api/settlement/batches`(`SettlementApiController`, 신규) — `SettlementBatchMapper.
  findByGym(principal.getGymId())`로 항상 **로그인한 관리자의 소속 지점만** 조회한다. 클라이언트가
  다른 지점 id를 넘길 방법 자체가 없음(파라미터로 안 받음) — LF01/LF02 두 지점 계정으로 교차
  호출해 서로의 데이터가 절대 안 보이는 것까지 확인.
- 매출 관리(`revenue`, 이 지점이 직접 수금한 현장 매출)와는 별개 화면 — 여기는 "본사로부터
  받은/받을 정산액"만 다룬다(COUNTER 채널은 애초에 정산 대상이 아니라 이 화면에 나타나지 않음,
  위 3-1-20 참고).
- `LockableCategories`에 `settlement` 카테고리 추가(경로 `/settlement`, `/api/settlement`) —
  매출/CRM매출과 동일하게 2차 비밀번호 잠금 및 직원(employee) 계정 영구 차단 대상에 포함시켰다.
  `settings.html`의 `LOCK_CATEGORY_LABELS`에도 "정산 내역" 라벨 추가.
- 검증: 로컬 서버 기동 후 JWT 쿠키(`crm_token`)를 LF01(gymId=1)/LF02(gymId=101) 각각으로 직접
  서명해 `/api/settlement/batches` 호출 — 각자 자기 지점 배치만(다른 배치는 0건) 정확히
  반환되는 것 확인 후 테스트 데이터 삭제.

### 3-1-22. 라커 상품 등록 시 실제 라커가 배정되지 않던 버그 수정 (2026-10-23)
"회원에게 상품을 배분했는데 적용이 안 된다"는 리포트로 조사. 개별/패키지 등록(`MyBatisMemberService.
addMembership()`) 어느 경로든 `type=LOCKER`로 등록해도 `membership.locker_id`를 한 번도 설정하지
않아, 결제 기록은 생기지만 실제 물리 라커와는 전혀 연결되지 않고 `/lockers` 화면엔 항상 "미배정"으로
남아있었다(운영 데이터 12건 전부 `locker_id IS NULL`로 재현 확인). `MemberMapper.insertMembership`의
SQL 자체는 처음부터 `locker_id`를 올바르게 받고 있어서, 문제는 전적으로 자바 서비스 계층이 그 값을
세팅한 적이 없다는 것이었음.
- `GET /api/lockers/available`(`LockerApiController`, `LockerMapper.findAvailableByGym`) 신규 —
  이 지점의 미배정 라커만 `{id, zoneName, lockerNumber}`로 반환, 회원상세 등록 모달의 드롭다운용.
- `MyBatisMemberService.addMembership()`의 개별/패키지 두 분기 모두에 `validateLockerAvailable()`
  검증 추가(라커 미선택 시 거부, 이미 배정된 라커 재선택 시 거부, 다른 지점 라커 거부) 후 실제
  `lockerId`를 멤버십 행에 반영. 패키지 분기는 기존에 `row.setLockerId(...)` 호출 자체가 없었음.
- `MemberApiController.addMembership()`에 `IllegalArgumentException` catch를 추가 —
  이게 없으면(수정 전 상태) 위 검증 실패 시 `GlobalExceptionHandler`의 범용 `Exception` 핸들러로
  떨어져 500 에러 페이지가 내려가고, 프론트의 `fetch().json()`이 HTML을 파싱하다 깨져 친절한
  에러 메시지(`"배정할 라커를 선택해주세요."` 등)가 전혀 안 뜨는 상태였음(이번에 같이 발견/수정).
- `members.html`: "개별 상품 부여"(종류=LOCKER)와 "구매 상품 구매"(선택한 패키지의
  `lockerEnabled===true`) 두 모달에 라커 선택 `<select>`를 추가해 `GET /api/lockers/available`로
  채우고, 선택값을 `lockerId`로 요청 본문에 포함.
- 검증: 로컬 서버 기동 후 실제 HTTP 호출로 라커 미선택 시 거부 → 선택 후 등록 시 `membership.
  locker_id`가 실제로 채워지고 `/api/lockers` 그리드에 올바른 회원명과 함께 "배정됨"으로 표시되는
  것, 이미 배정된 라커 재선택 거부까지 개별/패키지 두 경로 모두 확인 후 테스트 데이터(멤버십/
  패키지/라커구역) 전부 삭제. `./gradlew test` 통과.
- **주의**: 이 수정은 로컬에만 적용되어 있고 아직 커밋도 운영 배포도 안 된 상태다 — 운영에서
  "락커가 적용 안 된다"는 리포트가 또 들어오면 배포 여부부터 확인할 것.

### 3-1-23. "이용중인상품/회원권만료일/미납금"이 PT 구매 이후 영원히 갱신 안 되던 버그 수정 (2026-10-25)
위 3-1-22 조사 후 "락커 말고 이용권/PT/운동복도 배분이 적용 안 된다"는 추가 리포트로 재조사,
운영 DB 덤프(`linkfit_prod_check`)에서 실제 재현. `members.html` 회원 목록의 "이용중인상품(가격)"/
"회원권만료일(잔여일)"/"미납금" 컬럼은 `MemberMapper.xml`의 `memberSelect`가
`FROM membership ms WHERE ms.user_id=... AND ms.status IS NULL ORDER BY ms.end_date DESC LIMIT 1`로
회원의 전체 멤버십 중 "end_date가 가장 늦은 단 하나"를 대표로 뽑아 보여주는 구조였다. 그런데 **PT는
기간이 아니라 횟수로 관리되는 상품**이라 `end_date`를 등록일+3650일(약 10년 뒤, 무기한 처리용
placeholder)로 박아두므로, **PT를 한 번이라도 구매한 회원은 그 뒤에 새로 등록한 이용권/운동복/
락커가 몇 건이든 이 컬럼에 영원히 반영되지 않고 10년 전 PT 정보만 계속 표시**됐다 — 결제는
정상적으로 DB에 저장되는데 화면상으로는 "배분해도 효과가 없는" 것처럼 보이는 원인.
(실제 운영 회원 `cksgnlwo`로 재현: MEMBERSHIP/PT/LOCKER/ITEM을 8건씩 등록했는데 `membership_end`
계산 결과가 PT의 `2036-09-29`로 고정되어 2026-10-02에 새로 등록한 이용권(`2027-01-10` 만료)이
전혀 안 보였음. PT 세션 충전 자체는 매번 정확히 쌓이고 있어 그 부분은 정상이었음.)
- `MemberMapper.xml`의 "대표 상품" 서브쿼리 10곳(`membership_start`/`membership_end`/
  `current_product_name`/`current_product_price`/`unpaid_amount` + `minDaysLeft`/`maxDaysLeft`/
  `membershipEndFrom`/`membershipEndTo`/`minUnpaidAmount` 필터) 전부에 `AND ms.type != 'PT'` 추가 —
  동일한 서브쿼리 문자열이 그대로 반복되던 패턴이라 한 번에 일괄 수정됨. "유효회원"(3-1-10/3-1-11/
  3-1-14가 쓰는 `EXISTS(...status IS NULL AND end_date>=오늘)`) 판정은 PT를 포함하는 게 맞는
  별개 개념이라 건드리지 않음 — "대표 상품으로 뽑을 단 하나"를 고르는 로직에서만 PT를 제외.
- `ReRegistrationMapper.xml`("만료 및 예정 회원 관리" 페이지)의 `me` 서브쿼리(`MAX(end_date)
  FROM membership GROUP BY user_id`)와 `product_name` 서브쿼리도 동일한 원인으로 같은 버그가
  있어 — PT 구매 이력이 있는 회원은 영원히 "유효"로만 집계되어 재등록 대상에서 빠지는 문제였음.
  두 서브쿼리 모두 `type != 'PT'` 조건 추가(3-1-13에서 "범위 밖"으로 남겨뒀던 `status IS NULL`
  필터 누락은 이번 수정과는 별개 사안이라 그대로 남아있음 — 3-1-13 참고).
- 검증: 로컬 DB의 `jisoo_kim`(기존 PT 1건 보유)에게 실제 API로 신규 PT(10년 뒤 end_date 생성)와
  신규 MEMBERSHIP(한 달짜리)을 순서대로 등록 → 수정 전이었다면 PT의 `~2036` 날짜가 뜰 자리에
  `GET /api/members/jisoo_kim`이 정확히 새 MEMBERSHIP의 `membershipEnd(2026-11-25)`/
  `currentProductPrice`/`unpaidAmount`를 반환하는 것 확인. `ReRegistrationMapper`의 `me` 서브쿼리도
  동일 데이터로 직접 SQL 실행해 PT 제외 시 `2026-11-25`, 포함 시 `2036-10-22`로 달라지는 것을
  대조 확인. 검증 후 테스트로 추가한 멤버십 2건 삭제 + `pt_sessions_left` 원복. `./gradlew test` 통과.
- **주의**: 이 수정도 3-1-22와 마찬가지로 로컬에만 적용되어 있고 커밋/배포 전 상태다.

### 3-1-24. PT 등록해도 트레이너 앱에서 "원포인트 회원"으로 보이던 버그 수정 (2026-11-01)
"관리자에서 PT횟수를 넣어놨는데 앱 트레이너 모드에선 원포인트권을 받은 걸로 나온다"는 리포트로
조사. `pt_sessions_left`/`service_pt_sessions_left`(실제 PT 잔여) 자체는 등록 시점에 항상 정확히
충전되고 있었음 — 문제는 트레이너 앱의 "내 회원" 화면이 이 값을 직접 보지 않고
**`trainer_members.member_type`**(ENUM 'PT'/'ONE_POINT', 트레이너-회원 담당관계의 유형 분류)를
따로 보고 있는데, 이 컬럼이 **트레이너가 처음 배정되는 시점에만** 결정되고 그 뒤로는 절대
갱신되지 않는 구조였다는 것. 회원이 PT를 등록받기 "전에" 트레이너가 먼저 배정되면(가장 흔한
순서 — 가입 직후 트레이너부터 배정되는 경우가 많음) 이 컬럼이 `'ONE_POINT'`로 기본값 저장되고,
나중에 관리자가 실제 PT 세션을 등록/지급해도 이 컬럼은 영원히 그대로 남아 트레이너 앱에서는
계속 "원포인트 회원"으로 보임. 운영 DB 덤프(`linkfit_prod_check`)에서 실제로 이 상태인 회원
2명(`k970602m`: PT 70+서비스 300, `cksgnlwo`: PT 80 — 둘 다 `member_type='ONE_POINT'`)을 찾아
재현 확인.
- **PT 지급 시점에 동기화**: `MemberMapper`에 `hasPtSessions`(실제 보유량 확인)/`markPtMemberType`
  (해당 회원의 `trainer_members` 행을 `'PT'`로 전환, 이미 PT면 no-op) 신규 추가. PT를 지급하는
  모든 경로에서 양수(지급) 방향일 때만 `markPtMemberType` 호출 — 음수(회수/이전 출발지)일 때는
  건드리지 않아 "한 번 PT가 되면 세션이 0으로 내려가도 PT 분류를 유지"하는 기존 설계
  (`updateAssignedTrainer`가 기존 분류를 보존하던 방식과 동일한 철학)를 그대로 따름.
  - `MyBatisMemberService.addMembership()` 개별/패키지 PT 분기 2곳.
  - `PtApiController.adjustSessions()`(`PUT /api/pt/members/{id}/sessions`, SERVICE/PURCHASED
    공통) — `delta > 0`일 때만.
  - `MyBatisMemberService.transferPtSessions()` — PT 잔여 풀을 넘겨받는 대상 회원 쪽.
  - `MyBatisMemberImportService`(엑셀 일괄등록 PT 행) — `sessionCount > 0`일 때만.
- **트레이너 최초 배정 시점의 기본값도 수정**: `updateAssignedTrainer()`가 기존
  `trainer_members` 행이 없을 때 무조건 `'ONE_POINT'`로 기본값을 주던 걸, `hasPtSessions()`로
  실제 PT 보유 여부를 먼저 확인하도록 변경(PT부터 먼저 등록하고 트레이너를 나중에 배정하는
  순서에서도 틀리지 않게). lof-backend의 동일 패턴(`TrainerService.assignTrainerByMember()`,
  회원이 앱에서 직접 트레이너를 선택하는 경로)도 같은 방식으로 수정 — 자세한 내용은 lof-backend
  CLAUDE.md 참고.
- **이미 잘못 저장된 기존 데이터 백필**: `docs/sql/trainer_members_pt_backfill_20261101.sql` —
  `pt_sessions_left + service_pt_sessions_left > 0`인데 `member_type != 'PT'`인 행을 전부
  `'PT'`로 교정. 운영 덤프 복사본에 실행해 위 2명이 정확히 `PT`로 교정되는 것까지 확인(아직
  운영 DB 실제 적용은 안 함 — 코드 배포와 함께 실행 필요).
- 검증: 로컬 DB에서 `jisoo_kim`의 `trainer_members.member_type`을 일부러 `'ONE_POINT'`로
  뒤집어둔 뒤, 실제 관리자 로그인 세션으로 `PUT /api/pt/members/jisoo_kim/sessions`
  (`{target:'PURCHASED', delta:5}`)를 호출 → `member_type`이 즉시 `'PT'`로 전환되는 것 확인.
  이어서 `delta:-5`(회수)로 되돌려도 `member_type`은 `'PT'`로 유지(sticky 동작 의도대로)되는
  것까지 확인 후 `pt_sessions_left`를 원래 값(30)으로 정확히 복원. `./gradlew test` 통과.
- **주의**: 이 수정도 로컬에만 적용되어 있고 커밋/배포 전 상태다 — 백필 SQL은 운영 DB에
  아직 실행 안 함(2026-11-04에 `PROD_DEPLOY_20261104.sql`로 다른 미적용분과 묶음, 아래
  3-1-25 참고).

### 3-1-25. "지금 적용 필요한 SQL 파일 정리" — 운영 미적용 현황 재점검 (2026-11-04)
그동안 CLAUDE.md 곳곳에 "로컬 적용 완료·운영 미적용"으로 적어뒀던 항목들을, 운영 DB 덤프
(`linkfit_prod_check`, 2026-10-22 기준)에 직접 쿼리를 날려 하나씩 재확인했다 — 기록이 꽤
오래전부터 쌓여있어서 그사이 실제로는 (다른 세션/수동 작업으로) 이미 반영됐는데 이 문서만
안 갱신된 경우가 많았음.
- **이미 적용된 것으로 확인됨(더 갱신할 필요 없음)**: CRM 테이블 17개(위 "알려진 이슈 1번"
  갱신함), `PROD_DEPLOY_gym_scoping_20260825.sql`(gym_id 스코핑 전체, 14개 테이블 전부
  확인), `crm_user_trainer_employment_20260825.sql`(hire_date/work_status/resignation_date),
  `user_profiles_join_date_unknown_20260826.sql`, `gym_holiday_unique_key_fix_20260825.sql`,
  `crm_user_must_change_password_20260821.sql`, `maria/lof-admin/settlement_schema_20260928.sql`
  (settlement_ledger.product_id VARCHAR(100)), `maria/lof-admin/crm_users_legacy_admin_role_fix_
  20260929.sql`, `maria/lof-backend/member_tickets_paid_remaining_20260928.sql`
  (member_tickets.paid_remaining), lof-backend의 exercises description `\n` 이스케이프 수정.
- **실제로 아직 운영 미적용으로 확인된 것**(`docs/sql/PROD_DEPLOY_20261104.sql`로 한 파일에
  모음 — 전부 재실행 안전):
  1. `crm_user_manager_employee_role_20260824.sql` — `crm_users.role` ENUM에 manager/employee가
     없어서 매니저/직원 계정 생성(2026-08-24 배포분)이 운영에서 동작 불가능한 상태.
  2. `crm_reregistration_notes_20260825.sql` — 테이블 자체가 없어서 "만료 및 예정 회원 관리"
     메모 기능이 운영에서 전부 에러.
  3. `trainer_members_pt_backfill_20261101.sql`(3-1-24) — 실제로 PT 세션을 70~300회 보유한
     운영 회원 2명이 여전히 ONE_POINT로 잘못 분류된 상태인 것까지 재확인.
  4. (선택/파괴적, 급하지 않음) `drop_legacy_message_tables_20260826.sql` — 죽은
     `message`/`message_recipient` 테이블이 운영에 아직 남아있음. 코드는 이미 2026-08-26에
     전부 제거돼 참조하는 곳이 없어 장애 요인은 아님 — `PROD_DEPLOY_20261104.sql`엔 주석
     처리해 넣어뒀고, 원할 때 그 두 줄만 따로 실행하면 됨.
  각 항목은 `linkfit_prod_check`에 실제로 실행해 재실행해도 에러/중복이 없는 것(idempotent)과
  최종 스키마가 의도대로 나오는 것(role enum, 테이블 존재, `trainer_members.member_type='PT'`
  2건 전환)까지 확인.
- **아직 실제 운영 DB엔 적용하지 않음** — 백업 먼저 뜨고 트래픽 적은 시간대에 실행할 것. 이
  재점검은 2026-10-22 덤프 기준이라, 그 이후 운영에 추가로 뭔가 반영됐다면 이 목록이 다시
  어긋날 수 있음(실행 전 `docs/sql/PROD_DEPLOY_20261104.sql` 상단 쿼리로 먼저 현황 재확인 권장).

### 3-1-26. 상품 부여 500 에러 — 운영 컬럼 누락 + 500이 200으로 내려가던 문제 (2026-11-08)
운영에서 "관리자페이지 → 회원에게 상품 부여" 시
`Unknown column 'payment_method' in 'field list'`(`CrmSalesMapper.insert`)로 500 발생.
`recordSale()`이 트랜잭션 안에서 실패해 **상품 부여 전체가 롤백**되고 있었다.
- **원인 1 — 운영 DB 컬럼 누락**: `crm_sales.payment_method`(2026-10-25 "CRM 매출 결제수단"
  배포분이 쓰는 컬럼)가 운영에 없었음. 커밋 당시엔 "운영 스키마 동기화 먼저 확인" 이라고 남겨뒀는데,
  2026-11-04에 `PROD_DEPLOY_20261104.sql`을 만들 때 **CLAUDE.md에 "미적용"으로 적힌 항목만
  훑어서** 이 항목을 빠뜨린 게 직접 원인.
  → 재발 방지로 이번엔 문서가 아니라 **`information_schema`로 로컬 `linkfit` vs 운영 덤프의
  전체 컬럼(1019 vs 1077개)을 전수 비교**했다. 그 결과 실제 코드가 쓰는데 운영에 없는 컬럼은
  3개뿐이었음 — `crm_sales.payment_method`, **`product.duration_days`, `product.session_count`**
  (뒤 2개는 `ProductMapper.insert/update`가 써서 **상품 관리(/products) 등록·수정도 운영에서
  이미 같은 원인으로 깨져 있던 상태** — 아직 리포트는 없었지만 함께 수정). 나머지 차이는
  로컬 백업 테이블(`exercises_backup_local_*`)과 미사용 잔재(`onepoint_requests.note` —
  매퍼는 운영에도 있는 `notes`를 쓴다)뿐이라 대상 아님.
  → `docs/sql/PROD_DEPLOY_20261108_missing_columns.sql`(재실행 안전, information_schema 체크 기반).
    운영 덤프 사본에 2회 연속 실행해 결과 스키마가 로컬과 완전히 일치하는 것까지 확인.
- **원인 2 — 500이 HTTP 200으로 내려가던 버그(이게 더 중요)**: `GlobalExceptionHandler.
  isJsonRequest()`가 `Accept` 헤더에 `application/json`이 있는지로만 판정했는데, 화면들의
  `csrfHeaders()`는 `Content-Type`만 넣고 `Accept`는 안 보낸다(브라우저 기본 Accept는
  `text/html...`). 그래서 **`/api/**` 호출에서 예외가 나면 500 대신 Thymeleaf `error/500` 뷰가
  HTTP 200 + HTML로 내려가고**, 프론트의 `await res.json()`이 HTML 파싱 실패로 예외를 던져
  `alert()`조차 못 뜨고 **아무 일도 안 일어난 것처럼** 보였다. 이번 로그에도
  `ERROR [500] POST /api/members/.../memberships` 바로 아래 `ACCESS [←] ... → 200`이 함께 찍혀 있음.
  이게 이 세션에서 반복적으로 추적했던 "저장은 된 것 같은데 적용이 안 됨" 증상 상당수의 공통 원인.
  → `isJsonRequest()`가 `/api/`로 시작하는 URI면 Accept와 무관하게 JSON으로 응답하도록 수정.
    (화면 경로는 기존처럼 에러 페이지 렌더링 유지 — 동작 변화 없음.)
- 검증: 로컬에서 `crm_sales.payment_method`를 임시로 rename해 **운영과 동일한 에러를 그대로
  재현**한 뒤, Accept 헤더 없이(=브라우저 fetch와 동일) 상품 부여를 호출 → 수정 전이라면 200+HTML이
  내려갈 자리에 `HTTP 500` + `{"success":false,"message":"서버 오류가 발생했습니다."}`(JSON)가
  정확히 내려오는 것 확인. 컬럼 원복 후 같은 요청이 `200 {"success":true}`로 정상 성공하는 것까지
  확인. 검증으로 만든 membership/sale/crm_sales/settlement_ledger 행은 전부 삭제(원복 시 rename을
  써서 기존 18행 데이터 유실 없음 확인). `./gradlew test` 통과.
- **운영 적용 순서**: 컬럼 추가 SQL(`PROD_DEPLOY_20261108_missing_columns.sql`)을 **먼저** 실행해야
  상품 부여가 바로 정상화된다. 핸들러 수정은 코드 배포가 필요한 별개 항목(에러를 숨기지 않게 하는
  개선이라 SQL보다 급하진 않음).

### 3-1-27. 실무자 버그리포트 대응 + 운영 배포 (2026-11-10)
`링크온핏_개발자전달_통합버그리포트.md`(11/09, 15건) 대조 작업. 운영 서버 SSH 접근이 열려
실제 운영 DB/로그로 검증했다.
- **리포트 01·02(PT·회원권 배정 중단) = 3-1-26의 `crm_sales.payment_method` 누락**이었음.
  `addMembership()`이 PT/회원권/락커/운동복을 전부 같은 경로로 처리하며 끝에서 `recordSale()`를
  타므로 **모든 상품 배정이 동시 차단**됐고, "오류 응답 미확보"도 아래 핸들러 버그 때문이었다.
  11/10 08:22 운영 DB 컬럼 추가로 해소 → `addMembership()`이 실행하는 SQL 7개를 운영에서
  트랜잭션 재생 후 ROLLBACK해 전부 통과하는 것 재검수 완료(잔재 0건).
- **리포트 04 — CRM 구독등급 부여 시 티켓 미지급(수정함)**: `updateTier()`가
  `user_profiles.tier`만 UPDATE하고 티켓을 전혀 지급하지 않았다. 지급 로직
  (`setSubscriptionTickets`)이 **IAP 실결제 경로에만** 있어서, 관리자가 "인텐시브핏 부여"를 해도
  사진 0·영상 0으로 남아 "영상 피드백 이용권 없음"이 떴다.
  → `updateTier()`에서 등급의 월 지급량대로 FEEDBACK/PHOTO/VIDEO/ONE_POINT를 세팅.
  **지급량은 코드에 4번째 하드코딩을 추가하지 않고 `subscription_plans` 테이블을 읽는다**
  (IapVerifyService/linkonfit PaymentService에 이미 중복돼 있던 값과 전수 대조해 일치 확인 —
  오래 남아있던 "subscription_plans를 아무도 안 본다"는 기술부채를 이 경로에서는 해소).
  "이번 달 한도" 개념이라 증분이 아니라 **절대값**으로 세팅(IAP와 동일 의미), `FREE_FEEDBACK`
  (등급무관 월 2장)과 `paid_remaining`(단품 유료분, 정산 원장 연결)은 건드리지 않음.
  검증: 인텐시브핏→사진10·영상4·피드백100·원포인트1, 레귤러핏→사진4·영상1·피드백14로 등급별로
  정확히 다르게 지급되는 것과 BASIC 하향 시 회수하지 않는 것까지 실제 API 호출로 확인 후 원복.
  - **확정 필요한 정책 2가지**: ① 등급 하향/BASIC 전환 시 기존 잔량을 회수할지(현재는 회수 안 함 —
    이미 제공한 서비스를 뺏지 않는 쪽) ② 같은 등급을 다시 저장할 때 이미 쓴 잔량이 한도로
    복원되는 게 맞는지(현재는 절대값이라 복원됨 — 월 리셋과 동일 동작).
- **C24 재등록 요약 NPE(수정함)**: 3-1-25 전수 점검에서 발견. `GROUP BY` 없는 `SUM` 집계가
  대상 0건이면 전 컬럼 NULL 행이 나오고 **MyBatis는 그런 행을 Map이 아니라 null로 매핑**한다 →
  재등록 데이터가 아직 없는 지점에서 이 요약 카드가 500. null 가드 추가.
  (같은 패턴을 전 매퍼에서 정적 스캔해 5개를 위험군으로 추렸지만, 빈 지점 LF02로 라이브 테스트한
  결과 대시보드 3개는 정상이었다 — 정적 분석이 과다 탐지였고 실측이 정확했음.)
- **운영 배포 완료(11/10 11:33)**: `GlobalExceptionHandler` JSON 응답 수정(3-1-26) + 위 2건 +
  PT 분류 동기화(3-1-24)를 커밋(`66836f6`)·푸시 후 jar 교체·재시작. 기존 jar는
  `/opt/lof-admin/lof-admin.jar.bak_20261110_113317`로 백업. 배포 jar 체크섬이 로컬 빌드와
  일치하는 것, 클래스에 `/api/` 분기와 신규 쿼리가 들어있는 것, 전 서비스 active, 배포 후 신규
  에러 0건까지 확인. `./gradlew test` 통과.
  - **⚠️ 운영 DB 적용은 여전히 별도**: `PROD_DEPLOY_20261108_missing_columns.sql`은 적용 완료,
    `PROD_DEPLOY_20261104.sql`의 잔여 항목(레거시 message 테이블 DROP)은 미적용(급하지 않음).

### 3-1-16. 내부 쪽지함(inbox.html) — 단체쪽지 발송 + 새 메시지 회원 이름검색 (2026-08-27)
- **단체쪽지 보내기**: 헤더에 버튼 추가, 성별(전체/남자/여자)·이용상태(전체/유효/만료) 두 필터를
  AND로 조합해 대상 인원을 실시간 미리보기(`GET /api/inbox/broadcast-count`)한 뒤, 확인
  다이얼로그로 인원수를 보여주고 `POST /api/inbox/broadcast`로 대상 전원에게 개별 `crm_messages`
  행을 하나씩 발송(반복 insert — 대상 인원이 수백 명 수준이라 배치 최적화 없이도 충분).
  `CrmMessageMapper.findBroadcastTargets`/`countBroadcastTargets` 신규 — "유효" 판정은 3-1-10/
  3-1-14와 동일 기준(membership 아무 타입이나 status IS NULL AND end_date>=오늘).
- **새 메시지 — 회원 이름 검색**: 수신자 유형을 "회원"으로 선택하면 기존 "수신자 ID 직접입력"
  칸이 숨겨지고 이름 검색창이 나타남(staff.html/feedback.html에서 이미 쓰던 검색-선택 패턴 재사용,
  `/api/members?keyword=` 그대로 활용). 검색 결과 목록에 이름과 함께 성별·전화번호를 보여주고,
  선택하면 내부적으로 `cReceiverId`(hidden 아님, 그냥 다른 그룹으로 안 보일 뿐)에 채워짐 — 발송
  로직(`sendMessage()`)은 그대로. "관리자"/"트레이너" 유형은 기존처럼 ID 직접입력 유지(요청
  범위가 회원 검색이었음).
- **확인 요청 사항 — 회원관리 "쪽지" 탭에서 보낸 쪽지가 쪽지함에서도 관리되는지**: 실제 발송 후
  대조한 결과,
  - **회원관리(`members.html`) "쪽지" 탭에서 보낸 메시지는 `/inbox`의 "보낸 메시지함"에 그대로
    보임** ✅ — 둘 다 같은 `sender_id`(로그인한 관리자의 crm_users.id)를 쓰기 때문. 실제로
    보내서 확인함.
  - **회원이 앱에서 보낸 답장은 `/inbox`의 "받은 메시지함"에 안 보임** ❌ — 앱 쪽(`GymMessageService`,
    2026-08-26 구현)이 회원 답장을 특정 관리자가 아니라 지점 전체 앞으로 보내는 개념이라
    `receiver_id='GYM'`(고정 문자열)로 저장하는데, `/inbox`의 "받은 메시지함"은 로그인한 그
    관리자 개인의 `receiver_id`(=crm_users.id)로 필터링해서 구조적으로 안 맞음. 회원 답장은
    현재 **회원상세(`members.html`)의 "쪽지" 탭에서만** 볼 수 있음(그쪽은 회원 기준으로 조회해서
    문제없음). 실제로 회원 답장을 흉내낸 테스트 메시지를 넣어 두 화면 모두 확인함 — `/inbox`엔
    0건, 회원상세 쪽지 탭엔 정상 표시.
  - 이 gap을 고칠지는 별도 요청이 필요 — 고치려면 `/inbox`의 "받은 메시지함"을 "이 관리자에게
    온 것"이 아니라 "이 지점 회원들이 보낸 것 전체"로 개념을 바꿔야 해서 설계 판단이 필요함
    (여러 관리자가 있는 지점이면 "받은 메시지함"이 공유 사서함이 되는 셈).

### 3-1-17. "받은 메시지함" → "읽지않은 쪽지함"으로 개편, 메신저 개념 도입 (2026-08-27)
- 3-1-16에서 확인된 gap(회원의 앱 답장이 `receiver_id='GYM'`으로 저장되어 로그인 관리자 개인
  기준 "받은 메시지함"에서 구조적으로 누락되던 문제)을 해결하면서, 아예 쪽지함을 메신저 개념으로
  개편. "받은 메시지함"이라는 탭 자체를 없애고 **"읽지않은 쪽지함"**으로 대체:
  - 특정 관리자 개인이 아니라 **이 지점 전체 기준**으로, 회원이 보낸 미확인(`is_read=0`) 쪽지를
    **회원별로 그룹핑**해서 대화목록(메신저 스타일, 1행=1회원)으로 보여줌 — 개별 메시지 리스트가
    아님. `CrmMessageMapper.findUnreadMemberThreads`(상관 서브쿼리로 회원별 최근 내용/시각/미확인
    개수 집계 — `crm_messages.id`가 시간순 아닌 UUID라 MAX(id) 조인 방식 대신 사용) 신규.
  - 행을 클릭하면 단일 메시지 팝업이 아니라 **회원관리 상세모달의 "쪽지" 탭으로 바로 이동**
    (`/members?openId=<id>&tab=msg`) — 3-1-15에서 만든 `openId` 네비게이션 패턴을 `tab` 파라미터로
    확장(`openDetailModal(id, tab)`이 하드코딩됐던 `switchDetailTab('info')`를 대체). 이동한
    화면(`GET /api/members/{id}/messages`)이 기존에도 열람 시 `markMemberMessagesRead`를 호출하고
    있어서, 스레드로 들어가는 것만으로 자연스럽게 읽음 처리됨 — 별도의 "읽음" API 연동 불필요.
  - 배지(`GET /api/inbox/unread-count`)와 "모두 읽음"(`PATCH /api/inbox/messages/read-all`)도 옛
    "로그인 관리자의 receiver_id" 기준에서 "이 지점의 미확인 회원 메시지 전체" 기준으로 변경
    (`countUnreadMemberMessages`/`markAllMemberMessagesRead`). 기존 `findReceived`/`countReceived`/
    `countUnread`/구버전 `markAllRead(gymId, receiverId)`는 이 3곳에서만 쓰이던 게 확인되어 완전히
    제거(다른 호출부 없음, grep으로 확인).
  - `markRead(id, gymId)`(단건 읽음)는 "보낸 메시지함"/"공지사항" 탭의 기존 단일 메시지 보기
    팝업(`viewMsg`)에서 계속 쓰여서 그대로 유지.
  - 실제 서버 기동 후 JWT로 인증해 회원(`jisoo_kim`) 답장 2건을 직접 INSERT하여 검증: 그룹핑된
    응답에 회원 1명·미확인 2건으로 정상 집계, 회원상세 쪽지 탭을 열람하는 API를 호출하니 미확인
    쪽지함에서 정상적으로 사라짐(0건) — 확인 후 테스트 데이터 삭제.

### 3-2. 최초 로그인 비밀번호 변경 강제 (2026-08-21)
지점코드 발급으로 만들어진 gym_admin 계정은 전 지점이 `admin`/`linkonfit` 기본 비밀번호를
공유한다(`docs/admin-todo.md`에도 "보류"로 남아있던 항목). 이제 최초 로그인 시 1차(로그인)
비밀번호 변경 + 2차 비밀번호 생성을 강제한다.
- `crm_users.must_change_password` 컬럼(`docs/sql/crm_user_must_change_password_20260821.sql`) —
  lof-potal의 지점코드 발급(`GymService.issueBranchCode`)이 `1`로 세팅. 트레이너 승격 계정(앱
  비밀번호 위임 검증)은 기본 비밀번호를 쓰지 않으므로 대상 아님(컬럼 기본값 0).
- `MustChangePasswordInterceptor`(`WebConfig`에 `LockedCategoryInterceptor`보다 먼저 등록) —
  이 플래그가 켜진 계정은 `/change-password-first`/로그인/로그아웃/정적 리소스를 제외한 모든
  페이지·API를 차단한다(페이지는 리다이렉트, `/api/**`는 423). `LockedCategoryInterceptor`와
  동일한 "principal 없으면 통과 → 인터셉터가 최종 방어선" 패턴을 그대로 따름.
- `POST /api/auth/change-password-first` — `{currentPassword, newPassword, newSecondPassword}`.
  1차는 최소 4자리, 2차는 영문+숫자+특수문자 혼합 최소 8자리(대소문자 무관, 정규식
  `^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,}$`) — 검증 실패 시 에러, 성공 시
  `password_hash`/`second_password_hash`/`must_change_password=0`을 한 UPDATE로 원자적으로 갱신.
  이미 완료된 계정이 다시 호출하면 거부(이 엔드포인트는 최초 1회 전용).
- 실제 로그인(`admin/linkonfit`) → `/dashboard` 리다이렉트 → `/api/dashboard/**` 423 →
  `POST /api/auth/change-password-first` 검증 실패 3종 + 성공 → 플래그 해제 후 `/dashboard`
  정상 접근 → 새 1차 비밀번호로 재로그인까지 end-to-end 실제 호출로 검증함(테스트용 지점
  LF99는 검증 후 삭제).
- 확인 시점 기존 gym_admin 계정 0건이라 소급 UPDATE는 하지 않음 — 이미 발급된 계정 중
  기본 비밀번호를 안 바꾼 게 있다면 개별적으로 플래그를 켜야 함(마이그레이션 파일 주석 참고).
- **`/settings` 화면 — 온보딩 이후 1/2차 비밀번호 변경(2026-08-24)** — `change-password-first`는
  최초 1회 전용이라, 온보딩을 마친 뒤 비밀번호를 또 바꾸고 싶으면 방법이 없던 문제를 메움.
  `POST /api/auth/password`(신규, 1차 비밀번호만 변경, 최소 4자리) +
  `POST /api/auth/second-password`(기존 엔드포인트에 검증 강화 — 이전엔 빈 값만 아니면 통과했는데,
  이제 `change-password-first`와 동일한 정규식으로 2차 비밀번호 형식을 강제함). `settings.html`의
  "보안" 카드에 1차/2차 변경 폼을 나란히 둠. 로컬에서 오답/성공 케이스 실제 호출 + 변경된
  1차 비밀번호로 재로그인까지 검증함(테스트용으로 건드린 `admin` 계정의 비밀번호/2차 비밀번호는
  검증 후 원래 상태로 복원).

### 4. 로그인 쿠키에 `Secure`/`SameSite` 미설정 + CSRF 전역 비활성
`AuthApiController`에서 쿠키에 `HttpOnly`만 설정하고 `Secure`/`SameSite`는 없음. `SecurityConfig`도
CSRF를 전역 비활성화(`csrf.disable()`)한 상태라 브라우저 기본 동작에만 의존하고 있다.

### 5. 미사용(dead) 코드
- ~~`service/mock/` 패키지~~ — 2026-07-15 삭제 완료 (아무 곳에서도 참조하지 않는 것 확인 후 제거, 빌드 통과 확인)
- `service/AdminUserDetailsService.java` — 위 인증 방식 참고, 현재 아무 데서도 호출되지 않음 (정리 대상)

### 6. (수정 완료, 2026-08-24) 로그아웃 버튼이 전 페이지에서 실제로 동작하지 않던 문제
`fragments/sidebar.html`의 `th:fragment="sidebar(activePage)"`가 `<aside>...</aside>`까지만
감싸고 있었고, 그 뒤에 있는 `<script>`(`doLogout()`, `loadUnreadCount()` 등)와 2차 비밀번호
확인 모달(`#lockUnlockModal`)은 그 fragment 경계 밖에 있었다 — `th:replace="~{fragments/sidebar
:: sidebar(activePage)}"`로 포함하는 모든 페이지에 로그아웃 버튼 마크업은 보이지만 `doLogout()`
함수 자체가 없어(존재하지 않는 함수 호출, 브라우저 콘솔에만 조용히 에러) 클릭해도 아무 일도
안 일어났음. 2차 비밀번호 확인도 클라이언트 모달 없이 항상 `LockedCategoryInterceptor`의
서버 렌더링 폴백 페이지로만 떨어지고 있었던 것(기능은 동작하지만 UX가 원래 의도와 다름).
`<aside>`/모달/`<script>` 전체를 `<th:block th:fragment="sidebar(activePage)">`로 다시 감싸서
수정 — 실제로 렌더링된 페이지에 `function doLogout()`이 포함되는지, 여러 페이지(대시보드/회원
관리)에서 공통으로 되는지 확인함. 최소 `5f10142`(트레이너 계정 관리 개편) 커밋 이후부터 있던
버그로 추정 — 이번 세션에서 만든 코드가 원인은 아님.

---

## 개발 진행 현황

> 세부 항목별 체크리스트는 `docs/admin-todo.md` 참고 (섹터별로 훨씬 상세함).
> 아래는 그 내용을 기준으로 한 요약. CRM 관련 기능은 2026-07-15 로컬 DB 적용 완료로 로컬에서는
> 정상 동작 예상되나, **운영 DB는 아직 미적용**이라 운영 환경에서는 여전히 500 에러가 난다 (위 "알려진 이슈 1번" 참고).

### ✅ 완료 (코드 기준)

**보안 / 인증**
- Spring Security 7.x + JWT Stateless 인증 (`JwtCookieFilter`, `JwtUtil`)
- `crm_users` 기반 로그인 (`AuthApiController`, BCrypt 해싱) — 위 "알려진 이슈" 2·3·4번 참고
- CORS 설정 (`application-dev.yml`의 `app.cors.allowed-origins`)
- 로그아웃 쿠키 삭제 처리
- 지점코드 발급 계정 최초 로그인 시 1/2차 비밀번호 변경 강제 (위 "알려진 이슈 3-2번" 참고)

**백엔드**
- `ApiResponse<T>` 공통 응답 포맷, `GlobalExceptionHandler`(404/500)
- REST API Controller 20개, 도메인 클래스 33개, MyBatis Mapper 인터페이스+XML 28개
- `DailyStatsScheduler` — 일별 통계 집계(01:00) / 재등록 자동분류(06:00) — 로컬은 2026-07-15부터 정상 동작 예상 (운영은 아직 실패)
  **주의(2026-08-14 정정)**: "티켓 만료(00:05)"는 실제로 구현된 적이 없는 항목이었음(잘못된 문서 기록).
  `member_tickets` 테이블 자체에 만료일 컬럼이 없어(`remaining` 잔량만 존재) 시간 기준 자동 만료를
  걸 데이터가 없다. 무료 피드백 티켓의 월별 리셋은 lof-backend `TicketResetScheduler`가 별도로
  처리하는 것과는 다른 개념 — 그쪽은 "매달 초기화"고 여기서 말하던 건 "구매 후 N일 경과 만료"인데
  후자는 스키마부터 없다. 실제로 티켓 만료 기능이 필요하면 만료일 컬럼 추가부터 하는 스키마 설계가
  먼저 필요 — 임의로 만료 정책(기간 등)을 정해 구현하지 말 것.

**프론트엔드 — 최근 전면 개편분 (2026-06 커밋 기준)**
- 메시지 시스템 — `message_conversation`+`chat_message` 기반 재설계 완료 (레거시 `message`/`message_recipient`는 미사용)
- 출석 관리 — 기간탭, 회원별 현황, 장기 미출석, 유증(freeze) 관리 전면 개편
- 매출 관리 — 결제 내역, 구독권 현황, 티켓 판매, CSV 내보내기 전면 개편
- 수업 관리 — 수업 수정, 신청자 목록, 트레이너 일정 캘린더, 원포인트 신청 처리 전면 개편
- 사이드바 카테고리 개편 + 구독권/티켓 관리 페이지 신설
- 회원 등급(tier)·OT/PT 유형·담당 트레이너 지정, 헬스장 설정(`/settings`) 등 기존 기능

**신규 기능 (2026-07 ~ 08)**
- **관리자페이지 전용 계정 — 매니저/직원(2026-08-24)** — `/settings` "관리자페이지 계정 관리"
  카드에서 지점 관리자가 직접 추가 CRM 로그인 계정을 만들 수 있다. `crm_users.role`에
  `manager`/`employee` 추가(`docs/sql/crm_user_manager_employee_role_20260824.sql`).
  - **매니저** — 관리자(gym_admin)와 동등한 권한. 코드상 역할별 접근 제한 자체가 없어서
    (위 "알려진 이슈 2번" 참고) 별도 구현 없이 자동으로 동등해짐. 지점코드 발급 계정과
    동일하게 `must_change_password=1`로 생성돼 최초 로그인 시 1/2차 비밀번호를 직접 설정.
  - **직원** — `LockableCategories`에 정의된 2차 비밀번호 잠금 대상 카테고리 중 **대시보드만
    예외**(2026-08-24 수정 — 처음엔 대시보드도 막았다가, 랜딩 화면이라 항상 보여야 한다는
    요청으로 뺌)이고 나머지(회원/PT/재등록/출석/상품/피드백/상담/받은메시지함/CS/공지/직원
    관리/CRM매출/매출/설정)는 영구적으로 볼 수 없다. `LockedCategoryInterceptor`가 role이
    employee면 `category`가 "dashboard"가 아닌 한 `lockedCategorySet()`/언락 쿠키를 아예
    확인하지 않고 항상 차단 — 본인이 2차 비밀번호를 설정하고 실제로 검증에 성공해도
    해제되지 않는 것까지 실제로 확인함. 차단 시 메시지는 "권한이 없습니다."로 통일, 페이지
    직접 접근 시 뜨는 안내 화면의 이동 링크는 이제 안전하게 `/dashboard`를 가리킴(예전엔
    대시보드도 막혀있어서 `/lockers`로 대체했었음). 사이드바 쪽에서 막힌 메뉴를 아예 숨기는
    처리는 아직 안 함(서버 차단은 완전하지만, 클릭 후 막히는 UX라 프론트 폴리싱 여지가 있음).
  - `CrmUserMapper.insert()`에 `must_change_password` 컬럼을 추가했음 — 트레이너 승격 등
    이 메서드를 쓰는 다른 경로도 함께 영향받으니 새 호출부 추가 시 주의.
  - 계정 아이디 중복 확인은 `is_active` 무관하게 전체를 본다(`uq_crm_gym_username`이
    비활성 계정에도 걸려있어서) — `existsByGymIdAndUsernameAnyStatus`.
  - 실제 로그인 계정 생성 → 최초 로그인 강제 플로우 → 매니저 전체 접근/직원 전체 차단
    (언락 쿠키 우회 시도 포함) → 비활성화 시 로그인 차단 → 재활성화까지 로컬에서 전부
    실제 호출로 검증함(테스트 계정은 삭제).
- **회원 일괄 등록(엑셀, 2026-08-24)** — 타사 헬스장 CRM에서 회원 정보를 이관해올 때 사용.
  구독권/인앱 티켓 같은 앱 전용 데이터는 대상이 아니고, 순수 헬스장 정보(회원 기본정보 +
  이용권(회원권/PT/그룹) + 락커 + 운동복)만 다룬다. 두 가지 설계(① 타사 엑셀 그대로 받아 파싱
  vs ② 우리 템플릿 제공) 중 ②를 선택함 — 벤더마다 제각각인 포맷을 우리가 매번 파싱하는 것보다
  포맷 하나만 관리하는 쪽이 유지보수 비용이 훨씬 낮다고 판단.
  - `GET /api/members/import/template` — 헤더 21개 컬럼(A~U) + 예시 행 1개, 성별/회원권구분
    컬럼엔 엑셀 드롭다운(데이터 유효성 검사) 적용.
  - `POST /api/members/import` — 컬럼은 **헤더 텍스트가 아니라 위치(A~U)로 파싱**한다(사용자가
    헤더 문구를 바꿔도 안전하게 동작). 행 단위로 이름+연락처 중복(`existsByNameAndPhone`) 검사
    후 회원 생성, 이용권/락커/운동복은 각각 독립적으로 시도 — **회원 생성만 성공하면 이후
    단계가 일부 실패해도 그 행은 `success:true`로 보고한다**(재업로드 시 "이미 존재"로 막혀
    다시 시도할 방법이 없어지는 것을 방지, 실패한 항목은 회원 상세정보에서 수동으로 이어서
    등록). 완전 실패(이름/연락처 누락, 중복)만 `success:false`.
  - **이름+연락처가 기존 앱 회원과 일치하면 "앱 활성화"(2026-08-24 수정)** — 원래는
    `existsByNameAndPhone`(지점 무관 전역 매칭)이 true면 그냥 건너뛰기만 하고 끝이라, 이미
    앱에 가입한 회원이 새 지점 엑셀에 실려 있어도 그 지점에 전혀 연결되지 않는 문제가 있었음.
    지금은 `findIdByNameAndPhone`으로 실제 user_id를 찾아 `existsInGym(id, gymId)`으로
    "이 지점"에 이미 연결됐는지만 확인 — 아직 안 됐으면 새 회원을 만들지 않고 그 계정을
    `user_gym`에 연결(uq_user_gym이 (user_id, gym_id)라 한 회원이 여러 지점에 동시 소속 가능)
    한 뒤 이용권/락커/운동복은 그 기존 user_id로 이어서 등록. 이미 이 지점에 연결된 경우만
    진짜 중복으로 거부. 실제 회원(jisoo_kim)으로 신규 지점 업로드 → 연결 → 재업로드 시
    "이미 등록됨" 순서로 실제 검증함.
  - `MemberMapper.insertMembership()`을 `MemberService.addMembership()`(오늘 날짜 기준으로
    기간을 새로 계산하는 "신규 구매" 흐름)이 아니라 **직접** 호출한다 — 이관 데이터는 과거에
    이미 정해진 시작/종료일을 그대로 보존해야 하기 때문. PT는 종료일이 없으면
    `MyBatisMemberService.DEFAULT_UNLIMITED_DURATION_DAYS`와 동일한 3650일 무기한 처리를
    자체 상수로 복제.
  - 락커는 락커 **번호**만으로 매칭한다(구역까지는 못 맞춤) — `LockerMapper.findAvailableByGymAndNumber`
    로 해당 지점에서 그 번호의 미배정 라커를 찾고, 없거나 이미 배정돼 있으면 그 항목만 건너뛴다.
  - 담당 트레이너는 이름 텍스트로 받되 **자동 매칭하지 않는다** — 우리 트레이너 계정과 자동
    연결할 근거가 없어, 안내 메시지만 남기고 상세정보 화면에서 수동 지정하도록 함.
  - 실사용 시나리오(정상행/최소필드행/PT행/잘못된 값/필수값 누락/중복 재업로드)로 로컬에서
    실제 업로드 테스트 완료 — 처음엔 PT 행에서 `end_date NOT NULL` 제약 위반이 났었는데(PT는
    종료일 없이 올 수 있다는 걸 놓침) 위 무기한 처리로 수정 후 재확인함.
- **라커 관리(`/lockers`)** — 헬스장당 여러 구역(zone) 신설, 구역별 독립된 가로×세로 배치와 라커 번호
  자동 생성(세로 최대 10칸), 회원 배정은 기존 상품/결제(membership) 흐름 재사용, 그리드는 가로/세로
  각 20칸 타일 단위 페이지네이션
- **헬스장 가입 승인(`/gym-requests`)** — 앱에서 회원이 가입 신청(`user_gym.status=PENDING`)하면 승인/거절,
  대시보드 배너 + 사이드바 뱃지로 대기 건수 노출
- **트레이너 계정 관리 개편** — 기존 앱 회원을 이름+전화번호로 검색해 트레이너로 승격/권한회수, 승격된
  계정은 CRM 로그인 시 앱 비밀번호를 그대로 위임 검증. 관리자별 2차 비밀번호 + 사이드바 카테고리 잠금
  (`LockableCategories` + `LockedCategoryInterceptor`로 직접 URL 접근도 서버측 차단)
- **결제수단 관리** — 이용권 등록 시 신용카드/계좌이체/현금 기본 제공 + "기타결제수단추가"
- **상품 등록 관리 개편** — 상품 패키지(`ProductPackage`)로 이용권/PT/락커/운동복을 자유 조합, PT는
  기간 없이 횟수만 관리
- **회원권 등록 개편** — 할인금액/납부액(미납금)/결제수단, 이력 기준 자동분류(신규/재유입/재등록/단품결제,
  `membership.reg_type`), 이용권/락커/운동복 양도(`status='TRANSFERRED'`로 이력 보존)
- **PT 세션 실제 충전** — PT 상품 등록 시 `user_profiles.pt_sessions_left`가 실제로 충전되도록 수정
  (이전엔 등록해도 앱에서 못 쓰는 버그)
- **매출 관리 — 환불 이력 보존** — 환불 시 행을 삭제하지 않고 `refund_amount`/`refunded_at`/`refund_reason`에
  기록(전액/부분 환불), 통계는 `amount - refund_amount`로 집계
- **구독권/티켓 관리 — 사용내역 탭** — `ticket_logs`(그동안 기록만 되고 조회 화면이 없었음) 조회 UI,
  사진/영상 피드백권도 관리 대상에 포함
- **연락처 정규화** — 저장은 항상 숫자만, 화면 표시할 때만 3-4-4 하이픈 부여

**데이터 정합성/보안 수정 (2026-08-15, 전수 점검)**
- **환불** — 부분 환불 후 추가 환불이 영구 차단되던 버그 + `refund_amount`를 누적이 아니라 매번
  덮어써서 이전 부분환불액이 유실되던 버그 함께 수정 (`RevenueApiController`)
- **회원권 삭제** — 금액 이전 + PT 세션 환원 + 삭제가 트랜잭션으로 묶여있지 않아 중간 실패 시
  데이터가 어긋날 수 있었음 → `MemberService.deleteMembership`로 이동, `@Transactional` 적용
- **티켓 충전/차감** — 트랜잭션 미적용 + 잔액 부족으로 clamp된 경우 로그가 실제 변동폭을 반영하지
  못하던 문제 수정 (`MyBatisMemberService.chargeTicket`)
- **소유권/지점 스코핑** — 위 "알려진 이슈 3번"의 2026-08-15 항목 참고
- JSON 숫자 필드 언가드 캐스팅(잘못된 타입 전송 시 500) 방어 코드 추가

**인프라**
- `application-dev.yml` / `application-prod.yml` 환경 분리, prod는 환경변수 기반
- HTTP 요청/에러 로깅 강화 (502 추적 대응), Logback 파일 로깅 + 일별 `.gz` 로테이트

### ⏳ 미완료 / 우선순위 낮은 항목

| 항목 | 비고 |
|---|---|
| ~~CRM 테이블 17개 DB 적용~~ | ✅ 로컬 완료 (2026-07-15). **운영 DB 적용은 아직 남음** — 위 "알려진 이슈 1번" 참고 |
| **역할 기반 인가, 지점 스코핑** | 위 "알려진 이슈 2·3번" 참고 |
| 티켓 구매·재고 관리 (Sector 9) | `crm_ticket_purchases`/`crm_ticket_inventory` — 정식 출시 후 구현 예정 |
| 루틴 이행 이력 조회 | 앱 `routines` 테이블 연동 필요 (read-only) |
| FCM 푸시 알림 실연동 | 공지사항 `send_push` 컬럼 저장만, 실제 발송 미구현 |
| 트레이너별 매출 현황 | CRM 매출 집계 쿼리 추가 필요 |
| 역할 권한 분기 UI | super_admin / gym_admin / trainer 화면 차등 없음 |
| 테스트 코드 | 2개뿐 (`DailyStatsSchedulerTest`, `MyBatisReRegistrationServiceTest`) — 컨트롤러 20개 대비 매우 부족 |
| `AdminUserDetailsService` | 미사용 dead code — 정리 대상 (`service/mock/`은 2026-07-15 삭제 완료) |

---

## 실행 방법

```bash
# 빌드
./gradlew build -x test

# 실행
./gradlew bootRun

# 접속
http://localhost:17579
```

**Windows:**
```bat
gradlew.bat bootRun
```

---

## 디자인 시스템

라이트 테마 + 사이드바 다크 네이비. `common.css`에 CSS 변수로 정의됨.

| 변수 | 값 | 용도 |
|---|---|---|
| `--bg` | `#F6F8FA` | 페이지 배경 |
| `--surface` | `#FFFFFF` | 카드, 헤더 |
| `--surface-up` | `#F0F2F5` | 입력 필드, 버튼 배경 |
| `--accent` | `#0969DA` | 활성 탭, 링크, 포커스 |
| `--success` | `#1A7F37` | 유효 상태, 매출 |
| `--error` | `#CF222E` | 에러, 만기 상태, 삭제 |
| `--warning` | `#9A6700` | 경고, 정지 상태 |
| `--border` | `#D0D7DE` | 테두리 |
| `--text-primary` | `#1F2328` | 주요 텍스트 |
| `--text-secondary` | `#636C76` | 보조 텍스트 |
| `--text-muted` | `#818B98` | 비활성 텍스트 |
| 사이드바 배경 | `#1C2333` | 다크 네이비 |

---

## 주요 URL 목록

### 페이지

| URL | 설명 |
|---|---|
| `GET /login` | 로그인 페이지 |
| `GET /change-password-first` | 최초 로그인 비밀번호 변경(강제) — `must_change_password` 계정만, 완료 계정은 `/dashboard`로 리다이렉트 |
| `GET /dashboard` | 대시보드 |
| `GET /members` | 회원 관리 |
| `GET /staff` | 직원 관리 |
| `GET /classes` | 수업 관리 |
| `GET /attendance` | 출석 관리 |
| `GET /consults` | 상담 관리 |
| `GET /revenue` | 매출 관리 |
| `GET /settlement` | 정산 내역 (본사로부터 받은/받을 정산 배치, 조회 전용) |
| `GET /products` | 상품 관리 |
| `GET /messages` | 메시지 |
| `GET /pt` | PT 관리 |
| `GET /reregistration` | 재등록 관리 |
| `GET /feedback` | 구독권/티켓 관리 |
| `GET /lockers` | 라커 관리 |
| `GET /gym-requests` | 헬스장 가입 승인 |
| `GET /inbox` | 내부 쪽지함 (CRM, 읽지않은/보낸/공지) |
| `GET /cs` | CS 티켓 |
| `GET /crm-sales` | CRM 영업 현황 |
| `GET /announcements` | 공지사항 관리 |
| `GET /settings` | 헬스장 설정 |

### REST API

| 경로 | 컨트롤러 | 주요 기능 |
|---|---|---|
| `POST /api/auth/login` | AuthApiController | JWT 로그인 |
| `POST /api/auth/logout` | AuthApiController | 쿠키 삭제 로그아웃 |
| `POST /api/auth/change-password-first` | AuthApiController | 최초 로그인 강제 변경(1차+2차 비밀번호 동시 설정) — `must_change_password` 계정 전용 |
| `POST /api/auth/password` | AuthApiController | 1차(로그인) 비밀번호 변경 — 설정 화면, 온보딩 이후 상시 사용 |
| `/api/dashboard/**` | DashboardApiController | 통계 (members/classes/attendance/revenue/consults/crm-summary) |
| `/api/members/**` | MemberApiController | 회원 CRUD, 상태·등급·유형 변경, 티켓 조회·충전, 메모·태그, 트레이너 지정 |
| `GET /api/members/import/template` | MemberApiController | 회원 일괄 등록용 엑셀 템플릿 다운로드 |
| `POST /api/members/import` | MemberApiController | 타사 CRM 이관 — 템플릿 엑셀 업로드로 회원+이용권/락커/운동복 일괄 등록 |
| `/api/crm-accounts/**` | CrmAccountApiController | 관리자페이지 전용 계정(매니저/직원) 목록·생성·활성화 토글 |
| `/api/staff/**` | StaffApiController | 직원 CRUD, 역할 변경, 대시보드, 담당 회원 |
| `/api/classes/**` | ClassApiController | 수업 CRUD, 신청자 관리 |
| `/api/attendance/**` | AttendanceApiController | 출석 체크, 현황 조회, 유증 목록, 추이 |
| `/api/consults/**` | ConsultApiController | 상담 CRUD |
| `/api/products/**` | ProductApiController | 상품 CRUD |
| `/api/messages/**` | MessageApiController | 메시지 CRUD |
| `/api/revenue/**` | RevenueApiController | 매출 요약, 카테고리별 상세 |
| `GET /api/settlement/batches` | SettlementApiController | 이 지점의 정산 배치 목록(항상 자기 gymId로만 조회, 조회 전용) |
| `/api/memberships/**` | MembershipApiController | 회원권 이력, 만료 예정, 액션 처리 |
| `/api/pt/**` | PtApiController | PT 회원 목록, 티켓 조회·수정 |
| `/api/reregistration/**` | ReRegistrationApiController | 재등록 목록, 상태·메모·담당자 변경, 자동 분류 |
| `/api/settings/gym` | SettingApiController | 헬스장 설정 조회·수정, 오픈 여부 토글 |
| `/api/stats/**` | StatsApiController | 일별 통계 조회, 수동 집계 |
| `/api/feedback/**` | FeedbackApiController | 피드백 요청·티켓 관리, 설정 |
| `/api/inbox/**` | CrmInboxApiController | CRM 내부 쪽지 CRUD, 읽지않은 쪽지함(회원별 그룹), 단체쪽지 |
| `/api/crm-sales/**` | CrmSalesApiController | CRM 매출 목록, 요약, 목표 관리, 내보내기 |
| `/api/cs/tickets/**` | CsTicketApiController | CS 티켓 관리, 담당자·상태·응답 처리 |
| `/api/announcements/**` | AnnouncementApiController | 공지사항 CRUD, 발송 처리 |
| `/api/members/tickets/logs` | MemberApiController | 티켓(구독권/원포인트/피드백/사진/영상) 사용내역 조회 |
| `/api/lockers/zones/**` | LockerApiController | 라커 구역 CRUD(가로/세로/총개수) |
| `/api/lockers/**` | LockerApiController | 라커 목록 조회, 배정(assign) — 해제는 `/api/memberships/{id}` DELETE 재사용 |
| `/api/gym-join-requests/**` | GymJoinRequestApiController | 헬스장 가입 신청 목록, 승인/거절 |
| `/api/payment-methods/**` | PaymentMethodApiController | 결제수단 목록 조회·추가 |
| `/api/product-packages/**` | ProductPackageApiController | 상품 패키지 CRUD |

### 3-1-28. 앱(WebView)에서 트레이너 리포트 보기 — 리포트 전용 세션 (2026-12-21)
리포팅 미리보기 화면을 트레이너가 앱에서 직접 보게 하는 경로. **앱을 바로 고쳐 올리는 건
위험하다**는 판단으로, 앱에는 WebView 한 화면만 추가하고(기본 빌드에선 버튼이 안 보이는
플래그 뒤) 실제 화면은 이 저장소의 `/report-preview`를 그대로 띄운다 — 리포트 구성이
아직 자주 바뀌는 단계라 앱 재배포 없이 반영되는 쪽이 맞다고 판단.

- **왜 트레이너를 그냥 CRM에 로그인시키지 않았나**: 트레이너 CRM 계정은 이미 앱 비밀번호로
  lof-admin에 로그인된다(`AuthApiController`). 그런데 역할 기반 인가가 없어서(위 "알려진 이슈
  2") 로그인만 하면 회원·매출·설정까지 전부 열린다. 2차 비밀번호 잠금도 본인이 설정·변경할 수
  있어 벽이 못 된다. 그래서 **토큰 자체에 스코프를 박았다**.
- **`GET /report-preview/app`(`ReportAppBridgeController`, permitAll)** — 앱이 자기 JWT를
  `Authorization: Bearer`로 싣고 연다(`WebViewController.loadRequest(headers:)`). 이 토큰을
  **직접 파싱하지 않고** lof-backend `GET /api/users/me`로 검증한다(`app.backend.base-url`,
  dev `http://localhost:17577`) — 두 서버의 JWT 시크릿이 같다는 보장이 없고, lof-backend를
  고치지 않고도 되는 방법이라서. 응답의 `profile.loginId`(= `users.user_id`)로
  `crm_users.app_user_id`를 찾아 **활성 trainer**일 때만 `scope=report` 쿠키(2시간)를
  발급하고 `/report-preview?app=1&view=trainer&trainerId=…`로 리다이렉트한다.
  거절 시엔 `/login?reportAppError=…`로 보내 사유를 화면에 띄운다(앱엔 콘솔이 없어 기기에서
  원인을 알 방법이 이것뿐).
- **`ReportScopeInterceptor`(`WebConfig`에 가장 먼저 등록)** — `scope=report` 세션은
  `/report-preview`, `/report-preview/app`, 정확히 `/api/report-preview`, `/login`,
  `/api/auth/logout`, 정적 리소스만 통과. **`/api/report-preview/` 하위는 접두어로 걸리지
  않도록 따로 막는다** — `todo-templates`(매일 반복 항목 설정)와 `trainers`(지점 트레이너
  목록)는 지점 관리자용이다. `/api/**`는 403 JSON, 페이지는 `/report-preview`로 리다이렉트.
- **트레이너 필터링을 서버로 옮김** — `ReportPreviewService.build(..., scopeTrainerId)`가
  목록을 추리고 요약을 그 트레이너 행으로 다시 만든다. **스코프 id는 요청 파라미터가 아니라
  `principal.getReportTrainerId()`(토큰)에서만 읽는다** — 파라미터로 받으면 앱 세션이 남의
  담당 회원을 들여다볼 수 있다. 관리자 화면은 이 값 없이 호출해 기존처럼 화면단에서 추린다
  (같은 규칙이 양쪽에 있지만 경계는 서버가 쥔다).
- **`?app=1` 화면 모드** — 어두운 여백·닫기 버튼·"지점 전체 리포트 보기" 링크 없이 전체 화면.
  CRM에만 있는 "플로팅 버튼 → TODO 리스트 설정" 안내 문구도 뺀다(앱엔 그 버튼이 없다).
- **검증(로컬)**: 유효 토큰 → 쿠키 발급·리다이렉트, 무효/누락 토큰 → 로그인 화면에 사유 표시.
  리포트 세션으로 `/api/members`·`/api/dashboard/members`·`/api/revenue/summary`·트레이너
  목록·TODO 설정 전부 403, `/dashboard`·`/members` 접근은 `/report-preview`로 튕김. 응답에
  담당 트레이너 행만 실리는 것(요약 3명·만료·PT·대면·TODO) 확인. 관리자 세션은 지점 전체
  298명/미배정 294명 그대로. 390px 뷰포트(headless Chrome)에서 가로 스크롤 없이 차트 4개
  렌더되는 것까지 스크린샷으로 확인. 전 페이지 200, `./gradlew test` 통과.
- **운영 배포 시 필요한 설정**: `APP_BACKEND_BASE_URL`(기본 `https://api.linkonfit.co.kr`).
  lof-admin이 lof-backend로 아웃바운드 HTTP를 내는 첫 경로다 — 보안그룹/방화벽 확인 필요.
- **플로팅 버튼 → "트레이너 앱에서 보기"(2026-12-21)** — 앱을 빌드해 기기에 올리지 않고도
  앱 화면을 확인할 수 있게, 메뉴에 네 번째 항목을 추가했다. 트레이너를 고르면 `?app=1` 화면을
  **390px 폭 휴대폰 틀**에 넣은 iframe 팝업이 뜬다(폭을 고정하는 이유는 반응형 분기를 가르는
  게 폭이라서 — 높이는 화면에 맞춰 줄어들고 스크롤만 더 생긴다).
  **진입·권한 단계는 재현되지 않는다** — 실제 앱은 `/report-preview/app`에서 앱 JWT로 리포트
  전용 세션을 받지만, 이 미리보기는 관리자 세션으로 리포트를 바로 열어 **화면만** 같다(팝업
  하단에 그 사실을 적어 뒀다). 트레이너 목록은 "트레이너별 리포트 보기"와 **같은 응답을 공유**
  한다(`wireTrainerSubmenu`로 두 하위 메뉴를 같은 코드로 채움 — 같은 목록을 두 번 받지 않음).
  닫기는 X·ESC·틀 바깥 클릭 모두 가능(앱 화면 자체에는 닫기 버튼이 없으므로 바깥 클릭 경로가
  필요하다). `embed=1` iframe과 직원(employee) 계정에서는 메뉴·팝업 모두 제거된다.

### 3-1-29. 트레이너 리포트 — TODO를 맨 위로, 체크박스로 완료 표시 (2026-12-21)
트레이너가 받는 리포트의 본론은 "오늘 뭘 해야 하는가"다. 그런데 TODO가 요약 카드·차트 뒤의
접힌 섹션 중 하나였고 완료를 표시할 방법도 없었다.
- **TODO 섹션을 맨 위로** — 트레이너 스코프(`view=trainer`, 앱 포함)에서만 `liftTodoSection()`이
  TODO 머리·본문을 데이터 출처 경고 바로 아래로 옮기고 항상 펼친 뒤 접기 버튼을 없앤다.
  제목도 "출근체크 시 생성될 TODO" → "TODO 리스트". **지점 전체 리포트는 그대로**(그쪽에서는
  트레이너별 TODO가 여러 장 나오는 참고 섹션이라 접힌 채가 맞다).
- **완료 체크** — `report_todo_checks`(신규, `docs/sql/PROD_DEPLOY_20261221_report_todo_checks.sql`,
  로컬 적용 완료·운영 미적용) 한 테이블에만 쓴다. 원천 테이블은 건드리지 않고, TODO를 실제로
  "생성"하지도 않는다 — 계산된 목록에 체크 표시만 얹는 구조.
  - **`item_key`로 붙인다**: `tpl:<report_todo_templates.id>` / `auto:lessons` ·
    `auto:expiring` · `auto:pt-soon` · `auto:unassigned`. **제목을 키로 쓰지 않는 이유**는 항목
    이름만 바꿔도 과거 체크가 전부 끊어지기 때문. 서버가 허용 키를 화이트리스트로 검사한다
    (`tpl:` 뒤는 숫자만).
  - **기준일(`todo_date`)마다 따로** 쌓인다 — 날짜를 바꾸면 그 날짜의 체크가 보인다.
  - 트레이너가 없는 지점 공통 카드(담당 미배정 등)는 `trainer_id`가 없어 `'__GYM__'` 고정 키로
    저장한다(`ReportPreviewService.GYM_SCOPE_OWNER`).
  - **누구 몫인지는 앱 세션이면 토큰에서만 읽는다** — 본문의 `trainerId`를 믿으면 트레이너가
    남의 TODO를 체크할 수 있다. 관리자 세션(지점 전체·앱 미리보기)은 본문 값을 쓴다.
  - `POST /api/report-preview/todos/check`는 `ReportScopeInterceptor`에서 **유일하게 예외로 연**
    `/api/report-preview/` 하위 경로다(나머지는 전부 관리자용이라 403).
  - 저장에 실패하면 체크를 되돌리고 알린다 — 저장 안 된 채 체크돼 있으면 한 일로 착각한다.
  - "불가" 항목(OT 등 데이터 자체가 없는 것)은 체크박스를 아예 안 그린다.
- **`tinyint(1)`은 MyBatis가 `Boolean`으로 내려준다** — 처음에 `Number`로만 보는 헬퍼를 써서
  체크가 저장은 되는데 화면엔 안 켜졌다. 둘 다 받도록 수정(이 저장소의 다른 `tinyint` 매핑을
  새로 읽을 때도 같은 함정).
- 검증: 앱 세션으로 체크 → 재조회 시 유지 → 다른 기준일은 영향 없음 → 해제도 동작. 본문에
  남의 `trainerId`를 넣어도 자기 것으로만 저장되는 것, 잘못된 키 4종이 전부 거절되는 것 확인.
  브라우저에서 390px 앱 화면의 TODO가 맨 위에 펼쳐지고 체크 후 새로고침해도 유지되는 것,
  관리자 리포트는 순서·접힘·제목이 그대로인 것까지 확인. 전 페이지 200, `./gradlew test` 통과.

### 3-1-30. 트레이너 리포트 `?app=1` — 앱 화면처럼 보이게 정리 (2026-12-21)
`?app=1`은 그동안 "닫기 버튼과 지점 리포트 링크만 뺀 관리자 미리보기"였다. 앱 WebView에
그대로 띄우면 트레이너에게 **DB 스키마 이름(`linkfit_prod_check`), 개발 지시서 설명,
Batch 0 조사 결과, 테이블 정합성 메모**가 그대로 나갔고, 24px 패딩에 가로로 늘어선 조회
조건이 390px에서 어색했다. **앱 화면만 손봤고 지점 전체 리포트·트레이너별 리포트(CRM)는
그대로다** — CSS는 전부 `body.app` 아래에, JS는 `setupAppView()` 안에 모았다.

- **숨긴 것**(노드는 남긴다 — `render()`가 계속 그 칸에 값을 쓰므로 지우면 깨진다):
  데이터 출처 경고 박스(`#srcBox`), "이 화면에 나올 수 없는 항목"(`#sec-blocked` + 본문),
  담당 지정 두 경로 어긋남 메모(`#driftNote`), 표 머리의 테이블 이름(`.th-sub`),
  "이 화면에 대하여" 설명(`#noteBox`).
- **`user_profiles` 대조 컬럼(`.col-drift`)은 컬럼째 뺀다** — `.th-sub`만 숨기면 "담당 회원"
  헤더가 두 개 나란히 보여서 오히려 더 이상해진다(실제로 그렇게 보이는 걸 확인하고 고쳤다).
  이 컬럼은 애초에 관리자가 정합성을 볼 때 쓰는 값이다. 같은 이유로 차트 아래 설명도 앱에서는
  `담당 회원 N명` 한 줄로 바꾼다.
- **섹션 부제 중 내부 식별자만 골라 지운다** — `/^[A-Za-z_][A-Za-z0-9_]*$/`에 맞는 것
  (`RPT_SALES_EXPECTED`, `trainer_schedules`)만 제거하고 한글 설명("재등록자 제외 · PT 제외")은
  남긴다. 섹션마다 하드코딩하지 않으려고 패턴으로 처리했다.
- **섹션 건수(`— 1명` 등)는 자기 것만 나오는 칸에서 뺀다** — 앱에서 트레이너 표는 항상 자기
  한 줄, TODO는 항상 자기 몫이라 숫자가 정보를 주지 않는다(`trainerCount`/`todoCount`).
  제목도 "트레이너별 예상 세일즈" → "내 예상 세일즈", 페이지 제목은 "내 리포트".
- **조회 조건** — 라벨과 "조회" 버튼을 숨기고 날짜·기간만 남긴 뒤, **날짜를 바꾸면 바로
  불러온다**(앱에 버튼을 한 번 더 누르게 할 자리가 없다).
- **섹션을 카드로** — 전체 폭 구분선 대신 좌우 14px 여백의 카드. 펼치면 머리와 본문의 테두리가
  이어져야 해서 `toggleDetail()`이 `.sec-detail`뿐 아니라 **머리에도 `.open`을 붙인다**
  (`:has()`는 iOS 15.4 미만에서 안 먹어 클래스로 처리). 이 클래스는 관리자 화면에도 붙지만
  대응 CSS가 `body.app` 아래에만 있어 보이는 변화는 없다.
- **"조회 전용"이라는 문구를 뺐다** — 3-1-29로 앱에서 TODO 체크가 실제로 저장되므로 더 이상
  맞는 설명이 아니다.
- 검증: 390px headless Chrome에서 전 섹션을 펼친 상태로 화면에 **실제로 보이는 텍스트만**
  훑어 `linkfit_prod_check`·`trainer_members`·`user_profiles`·`trainer_schedules`·
  `RPT_SALES_EXPECTED`·`report_`·`Batch 0`·`개발 지시서`가 하나도 없는 것, 표 머리에 "담당 회원"이
  한 번만 나오고 머리 7칸·본문 7칸으로 맞는 것, 가로 스크롤이 없는 것(390 == 390) 확인.
  관리자 리포트는 컬럼 8개·`.th-sub`·`#driftNote`·`#srcBox`·건수 표기·TODO 접힘이 전부
  그대로인 것을 같은 방식으로 대조. 전 페이지 200(`/classes` 302는 기존), `./gradlew test` 통과.

### 3-1-31. ZZ99 가상 지점 — MAK 637명 합성 데이터 로컬 적재 (2026-12-23)
리포팅/CRM을 실제 운영 규모로 돌려보기 위한 **테스트 전용 지점**. 원본은 워크스페이스 루트의
MAK 가상운영 637명 엑셀(27시트, 2026-10-01~12-23 가상 이력 + 12-24 이후 예정분, **2026-12-26 삭제됨**). **합성 데이터이며 실제 회원/트레이너 개인정보가 없다** — 이름은 가상, 연락처는
`010-9900-xxxx` 합성, 이메일은 `.invalid` 도메인. 엑셀 `27_START.HERE` 시트가 "운영 DB 직접
입력 금지"를 명시하고 있고, **로컬 `linkfit`에만 넣었다**(운영 미적용).

- **시드 스크립트는 `docs/seed-local/`** — 마이그레이션(`docs/sql/`)이 아니다. 실행 방법·
  시트↔테이블 매핑표·적재 후 실측 검증표는 그 디렉터리 `README.md` 참고.
  **phase a → id 맵 → phase b 2단계**로 나뉜다(상품/루틴/대화방의 auto_increment id를 뒤
  단계가 참조해서). phase a 맨 앞에서 ZZ99 범위(`gym_id`, `user_id LIKE 'zz99\_%'`)만 지우고
  다시 넣으므로 **재실행 안전** — 실제로 전체를 2회 연속 돌려 행수가 동일하고 `gym` 행이
  중복되지 않는 것까지 확인했다.
- **계정**: CRM 지점코드 `ZZ99` / `admin` / `admin1234`(로컬 LF01·TT22와 같은 BCrypt 해시
  재사용). 트레이너 CRM 계정 `zz99_t01`~`t05`는 앱 비밀번호 위임 검증 경로를 타므로
  `user_auth`의 해시로 로그인된다(역시 `admin1234`). `must_change_password=0`으로 둬서
  최초 로그인 온보딩 없이 바로 들어가진다 — 지점코드 발급(lof-potal) 경로와 다른 점.
- **user_id 규칙**: 회원 `zz99_m0001`~`zz99_m0637`, 트레이너 `zz99_t01`~`zz99_t05`.
  엑셀의 가상 ID를 그대로 보존하라는 요구(`data_mapping` 시트)에 맞춘 것이고, 접두어 덕분에
  정리 DELETE를 지점 범위로 안전하게 좁힐 수 있다.
- **담당 지정은 두 경로 모두에 쓴다** — `user_profiles.trainer_id`와 `trainer_members` 양쪽.
  리포트의 정합성 지표(`drift`)가 0/0으로 나오는지가 이 적재의 검증 포인트 중 하나였다
  (실제로 `onlyInProfile=0, onlyInTrainerMembers=0`).
- **적재 결과 교차검증** — 엑셀 `01_요약` 시트의 집계와 DB 집계를 대조해 **월별 PT/FC/부가상품
  등록매출 9개 값, 월별 방문회원 3개, 질문 회원·건수 6개, PT 회원 223, 앱 연결 382가 전부
  일치**. 매핑이 틀리면 이 숫자들이 어긋나므로 사실상 전 구간 검증이 된다.
  단, CRM 대시보드 "유효 회원"(596)은 시트의 `회원상태=유효`(554)와 다르다 — CRM은 락커·운동복을
  포함한 모든 이용권 중 하나라도 만료 전이면 유효로 세기 때문이며 정의 차이지 적재 오류가 아니다.
- **미매핑 시트**: 11_수업일지(12_출석의 PT수업 1,782건과 동일 집합), 17_관계관리이력,
  18~20 영업기회/참여자/컨택이력, 22~26 목표·주간/월간보고·월별회원현황. 이 영역은 리포팅
  지시서의 `report_*`(계산 결과) 도메인이라 받아줄 원천 테이블이 없다 — 억지로 기존 테이블에
  밀어넣지 않았다.

**`report.preview.schema`를 비웠다(`application-dev.yml`)** — 리포트 미리보기가 운영 덤프
사본(`linkfit_prod_check`)이 아니라 **현재 접속 DB(`linkfit`)**를 읽는다. 원래 이 설정은
"로컬 linkfit은 전 테이블 100행 미만이라 화면이 비어 보인다"는 이유로 넣은 것인데, ZZ99가
들어오면서 그 전제가 사라졌다. 전환 후 ZZ99 리포트가 트레이너 5명(담당 128/128/127/127/127,
시트와 일치)·기준일 대면 예정 48건·PT 보유 219명으로 뜨는 것, TT22는 전환 전후 숫자가 동일한 것
(로컬 `linkfit`과 덤프의 TT22가 이미 같은 상태라서)까지 확인했다.
**주의: 덤프에만 있는 지점(TS99 링크온핏 광주점)은 이제 리포트에서 보이지 않는다** — 운영
덤프와 대조할 일이 생기면 이 값을 `"linkfit_prod_check."`로 되돌릴 것.

화면의 "운영 덤프 사본이라 최신이 아니며…" 경고 두 곳(데이터 출처 박스, 하단 설명)은 전환 후
거짓이 되므로 **스키마에 따라 문구가 갈리게** 했다. 판정은 화면이 `schema` 문자열을 비교하는
대신 서버가 `liveSchema`(= `report.preview.schema`가 비었는가)로 내려준다 — 라벨만 바뀌어도
깨지는 비교를 피하려고. 덤프를 읽을 때의 문구는 그대로 유지된다.

### 3-1-32. 운영 배포 — 리포팅 미리보기·TODO 전체 (2026-12-24)
`c27f9e8`(엑셀 일괄등록 매출 누락 수정)부터 `00aa783`까지 **12개 커밋을 운영에 반영**했다.
리포팅 에이전트 미리보기(플로팅 버튼·팝업 리포트·차트 첫 장), TODO 리스트 설정/완료 체크,
앱 WebView 진입점(`/report-preview/app`), 트레이너 앱 화면(`?app=1`), 그리고 엑셀 일괄등록이
매출을 전혀 기록하지 않던 버그 수정(`SaleRecorder` 분리)이 전부 여기 포함된다.

**적용 순서는 SQL 먼저, jar 나중** — 새 코드가 쓰는 테이블이 없으면 TODO 관련 호출이
그 자리에서 500을 낸다(3-1-26과 같은 함정).

- **운영 DB(2026-12-24 21:5x)**: `report_todo_templates`, `report_todo_checks` 두 테이블 생성.
  둘 다 `CREATE TABLE IF NOT EXISTS` 순수 추가라 기존 데이터에 손댈 것이 없어 별도 백업 없이
  적용했고, **2회 연속 실행해 멱등성과 최종 인덱스 구성까지 확인**했다.
- **이미 적용돼 있던 것**: `PROD_DEPLOY_20261212_locker_numbering.sql`(`locker_zone.numbering_axis`/
  `numbering_direction`)과 `PROD_DEPLOY_20261212_product_package_gx.sql`(`product_package.gx_*` 3개)은
  **12/12 배포 때 이미 운영에 들어가 있었다**(`information_schema`로 확인). 파일만 `docs/sql/`에
  남아 "미적용"으로 보이고 있었던 것 — 이 저장소의 관례대로 네 파일 모두 삭제했다.
  **기록이 아니라 `information_schema`를 봐야 한다**는 3-1-26의 교훈이 또 한 번 맞았다.
- **jar**: 기존 것(12/13 빌드)을 날짜 접미사 백업으로 남긴 뒤 교체했다(위치·명명은 3-1-27과 동일).
  로컬 빌드와 배포본의 sha256이 일치하는 것, `Started LinkFitAdminApplication in 7.301 seconds`,
  기동 후 ERROR 0건을 확인했다. 되돌리려면 그 백업을 제자리에 복사하고 재시작하면 된다
  (단, 새로 만든 두 테이블은 그대로 둬도 무해 — 구버전 코드는 이 테이블을 보지 않는다).
- **`report.preview.schema`는 운영에서 비어 있다**(`@Value("${report.preview.schema:}")` 기본값).
  즉 운영 리포트는 **운영 DB 실데이터**를 그대로 읽는다 — 로컬에서 쓰던 덤프 사본
  (`linkfit_prod_check`)은 운영에 존재하지 않고, 설정도 `application-dev.yml`에만 있다.
- **`APP_BACKEND_BASE_URL`은 설정하지 않아도 된다** — `application-prod.yml`의 기본값이 맞고,
  운영 서버에서 백엔드로 실제 아웃바운드가 나가는 것을 확인했다(무효 토큰으로 호출해 백엔드가
  돌려준 401을 받음 = 경로가 열려 있음). 이 저장소에서 외부로 나가는 첫 경로라 확인이 필요했다.
- **검증**: `/login` 200(공인 도메인 포함), `/dashboard`·`/members`·`/report-preview` 비로그인
  302, 신규 API 3종(`/api/report-preview`, `…/trainers`, `…/todo-templates`) 비로그인 차단,
  앱 브리지의 토큰 없음·무효 토큰 거절 문구까지 실제 호출로 확인. 배포 당시 오늘 5xx 0건.

**남은 것 — 엑셀 일괄등록 과거분 매출 백필은 운영 미적용**: `docs/sql/local/
BACKFILL_import_sales_20261220.sql`은 지시에 따라 로컬 전용으로 두고 있다. 코드 수정은
**앞으로 들어올 건만** 처리하므로, 짐투투(TT22)처럼 이미 엑셀로 이관된 이용권
(92건 / 45,747,000원)은 여전히 매출 0원으로 보인다. `sale`/`crm_sales`/`settlement_ledger`에
행을 새로 넣는 쓰기 작업이라 별도 승인이 필요하다.

### 3-1-33. 리포트 — 계정 id를 연락처로 교체, 이름 마스킹 해제, 예상 세일즈 "리스트 보기" (2026-12-25)
**지시서 규칙 2(리포트 본문에 이름·전화번호 미출력)를 이 화면에 한해 사용자 지시로 뒤집었다.**
실제로 재등록·전환 세일즈 연락을 하려면 누구인지와 연락처가 보여야 하는데, 기존 화면은
`김*수` 같은 마스킹 이름과 `zz99_m0001` 같은 계정 id만 보여줘 명단으로 쓸 수 없었다.
**이 결정은 `/report-preview` 계열에만 적용된다** — 푸시 본문·로그·`report_*` 테이블에
개인정보를 남기지 않는다는 나머지 규칙은 그대로다. 이메일·대화 원문·트레이너 메모도 여전히
조회하지 않는다(매퍼 SELECT 목록에 컬럼이 없다).

- **마스킹 제거**: `ReportPreviewService`의 `mask()`/`maskInPlace()`를 삭제했다. 이름이 비어
  있는 행에 `(이름없음)`을 채워 주던 것도 이 메서드였으므로, 그 폴백은 화면의 `nm()` 헬퍼로
  옮겼다 — MyBatis는 NULL 컬럼을 결과 Map에 아예 넣지 않아서 그냥 지우면 빈 칸이 된다.
- **연락처 조회 추가**: `ReportPreviewMapper.xml`의 SELECT 7개에 `user_profiles.contact`를
  `memberPhone`/`trainerPhone`으로 추가했다. 저장값은 숫자만이라 하이픈은 화면(`formatPhone`)에서
  붙인다(저장 규칙 그대로). 연락처가 없는 행은 빈 칸 대신 `연락처 없음`으로 표시한다 —
  연락이 안 되는 대상이라는 게 명단에서 보여야 한다.
- **`계정 id` 칸 → `연락처` 칸**: 트레이너별·회원권 만료 대상자·담당 미배정 세 표와 TODO 카드
  머리, 트레이너 스코프 안내줄, 플로팅 버튼의 트레이너 선택 메뉴(두 하위 메뉴 공통). 계정 id는
  화면 전환에 계속 쓰이므로 `data-trainer-id`/URL 파라미터로는 그대로 남는다.
- **예상 세일즈 "리스트 보기"**: 트레이너별 표는 "몇 명"까지만 알려줘서, 같은 섹션 머리에
  두 번째 버튼을 달고 회원 단위 명단 패널을 추가했다. 지시서 2.1.1의 대면 여부 구분을 그대로
  따라 **금일 대면 예정자 / 대면 예정 없는 회원** 두 묶음으로 나눈다.
  - **추가 쿼리·추가 엔드포인트 없음** — 이미 내려오는 `expiring`·`ptEstimates`·`lessons`를
    화면에서 합친다. 조회 전용 성격을 유지하는 쪽이 안전하고, 트레이너 스코프(`scopeToTrainer`)
    필터가 이미 걸린 뒤라 앱 세션에서도 자기 담당만 나온다.
  - 대상 = 회원권 만료 대상 ∪ PT 소진 임박(`depletingSoon`). 한 회원이 두 사유에 모두 걸리면
    **한 줄로 합치고 사유만 쌓는다**(이용권·락커·운동복이 같은 날 끝나는 경우가 흔하다).
    지시서의 세 번째 축인 "OT 상시 대상"은 OT 데이터 자체가 없어 빠지며, 그 사실을 패널 하단에
    적어 둔다.
  - **`toggleDetail()` 수정 필요했음** — 머리에 `.open`을 붙일 때 `previousElementSibling`을
    썼는데, 한 섹션에 패널이 둘이면 뒤 패널의 앞 형제는 머리가 아니라 **앞 패널**이다.
    그대로 두면 리스트를 열 때 접어둔 트레이너 표까지 같이 펼쳐진다 — `.sec-head`일 때만 붙이도록 고쳤다.
  - **앱(`?app=1`) 레이아웃**: 390px에서 5칸은 이름이 한 글자씩 끊긴다. 자기 리포트라 늘 자기
    이름인 `담당 트레이너`(`.col-owner`)를 빼고, `금일 일정`(`.col-when`)은 칸 대신 이름 아래
    줄로 넣었다(`.when-inline`). 이름·연락처·사유 칩은 `nowrap`.
- 검증: ZZ99(가상 지점)로 관리자·트레이너 스코프·앱 390px 세 화면을 headless Chrome으로 실제
  클릭해 확인했다 — 리스트 보기를 눌러도 트레이너 표는 접힌 채인 것, 금일 대면 4명/연락 28명으로
  갈리는 것(합 32명 = 만료 대상 회원 수), 본문에 마스킹(`김*`)·계정 id(`zz99_`)가 0건이고
  연락처가 정상 표기되는 것, 앱 화면에 스키마명·지시서 문구가 새지 않고 페이지 가로 스크롤이
  없는 것(390==390), 세 화면 모두 콘솔 에러 0건. PT 소진 임박 분기는 ZZ99에 PT 사용 이력이
  없어 실제로는 0건이라 합성 데이터로 한 번 더 태워 확인했다(이름·연락처·담당이 모두 없는
  행의 폴백 포함). `./gradlew test` 통과.

### 3-1-34. 운영 배포 — 리포트 연락처 표기·마스킹 해제·세일즈 리스트 보기 (2026-12-25)
3-1-33을 운영에 반영했다(`7c0956c` 배포 기록 + `239e97b` 기능). **스키마 변경이 없는 jar 단독
배포** — 추가한 `user_profiles.contact`는 회원관리·엑셀 내보내기가 이미 쓰고 있는 기존 컬럼이라
운영 DB에 적용할 SQL이 없다(3-1-32처럼 "SQL 먼저" 순서를 지킬 필요 자체가 없는 경우).
- 기존 jar를 날짜 접미사로 백업한 뒤 교체(위치·명명은 3-1-27과 동일). 로컬 빌드와 배포본의
  sha256 일치, `Started LinkFitAdminApplication in 7.474 seconds`, 기동 후 ERROR 0건 확인.
  되돌리려면 그 백업을 제자리에 복사하고 재시작하면 된다(DB 변경이 없어 롤백에 조건이 없다).
- 배포본 검증은 파일이 아니라 **jar 안의 리소스를 직접 열어** 대조했다 — `report-preview.html`에
  "리스트 보기"·"연락처"가, `ReportPreviewMapper.xml`에 `memberPhone`이 들어 있는 것 확인.
  (`계정 id`가 1건 남는데 설명 문구이고 컬럼 머리가 아니다.)
- `/login` 200(공인 도메인 포함), `/dashboard`·`/report-preview`·`/api/report-preview` 비로그인
  302. 기동 이후 ERROR 0건 — 로그에 남은 4건은 전부 재시작 전(00:25, 06:46) 것으로, POST 전용
  로그인 엔드포인트에 GET을 날린 스캐너 트래픽이다(이 배포와 무관한 기존 노이즈).
- **운영 관리자 세션으로 화면을 직접 열어보지는 않았다** — 실제 회원 이름·연락처가 뜨는 화면이라
  확인용으로라도 열지 않는 쪽을 택했다. 화면 동작 검증은 ZZ99(합성 데이터) 로컬에서 끝냈다(3-1-33).

### 3-1-35. ZZ99 — 진행한 PT/OT 수업 더미 데이터, 예상 소진일 계산 활성화 (2026-12-25)
리포트의 "예상 소진일"이 ZZ99에서 전원 **추정 불가**였다. 원인은 `ReportPreviewMapper.
findPtDepletion`이 보는 유일한 원천이 `ticket_logs`(PT/USE)인데 ZZ99 시드가 그 테이블을
아예 안 만들었기 때문(엑셀에 차감 이력 시트가 없다). **로컬 `linkfit`에만** 넣었고 운영은
건드리지 않았다 — 실행 방법·건수·설계 이유는 `docs/seed-local/README.md` 참고.
- **PT 세션 차감은 난수가 아니라 파생** — 이미 적재된 `attendance`(type='PT', 실제로 진행한
  PT 수업 1,782건)에서 1:1로 만들었다. 날짜를 따로 지어내면 "수업은 안 했는데 세션만 빠진 날"이
  생겨 출석과 어긋난다. 차감 시각은 체크인 +1시간(수업을 마치고 빠지는 순서).
- **잔여 세션은 깎지 않았다** — `pt_sessions_left`를 차감분만큼 줄이면 3-1-31에서 맞춰 둔
  "PT 회원 223" 대조가 깨진다. 리포트는 잔량과 사용 로그를 따로 읽으므로 계산에는 문제가 없다.
- **OT는 `class_session`(type='OT') + `class_attendee` + `attendance`(type='OT')** — 271건.
  `trainer_schedules.type`은 `enum('PT','ONE_POINT')`라 OT 값이 없고 스키마 변경은 금지라,
  수업 관리가 쓰는 `class_session`(varchar)에 넣었다. 원포인트로 섞으면 원포인트 통계가 오염된다.
- **결과(기준일 12-25)**: PT 보유자 219명 중 추정 가능 198 · 소진 임박 23(월간) / 10(주간).
  예상 세일즈 대상이 32명 → **54명**(회원권 만료 32 + PT 소진 23, 중복 1)으로 늘고, 트레이너
  TODO에 "PT 소진 임박 대상 연락 N명"이 **가능**으로 뜬다. 추정 불가 21명은 일부러 남겼다.

**같이 고친 것 — `class_session`에 행이 생기자 드러난 잠복 버그**: `ClassSession.trainerId`가
`Long`인데 `class_session.trainer_id`는 `users.user_id`(varchar)를 담는다. OT 수업을 넣자마자
`GET /api/classes`가 `value 'zz99_t02' cannot be decoded as Long`으로 500이 났다. **이 테이블이
DB 전체에 0행이라 그동안 한 번도 터지지 않았을 뿐**, 트레이너를 지정한 수업을 하나라도 만들면
운영에서도 수업 목록이 깨진다(등록 역시 JSON 바인딩에서 막힌다). 필드를 `String`으로 고쳤다 —
매퍼 파라미터·필터·서비스는 이미 전부 String이라 도메인 한 곳만 어긋나 있었다. 수정 후 OT 271건
목록·신청자 조회·전체 타입 목록이 전부 정상.

**문구 정정**: "OT 상시 대상"의 불가 사유가 "OT 데이터 자체가 없음"이었는데, 이제 OT 수업 기록이
들어왔으므로 거짓이 된다. **리포트가 `class_session`을 읽지 않는다**는 쪽으로 바꿨다(사실 관계가
그쪽이고 다른 지점에도 그대로 맞는 설명이다). 이 축을 실제로 연동하려면 "상시 대상"을 가를 기준이
필요한데 그건 아직 `[결정 필요]`다 — OT를 받은 적 없는 회원인지, OT만 받고 PT를 안 산 회원인지.

**앱 리스트 레이아웃 보정(같은 날)**: PT 사유 문구("PT 잔여 3회 · 0.4개월 뒤 소진 예상")가 길어
390px에서 표가 가로로 밀렸다(표 409 / 래퍼 336). 3-1-33에서 `금일 일정`을 이름 아래로 내린 것과
같은 방식으로 **세일즈 사유도 칸(`.col-reason`)을 숨기고 이름 아래 줄(`.reason-inline`)로** 내렸다.
칸(td)은 이름이 한 글자씩 끊기지 않게 `nowrap`이라, 사유 블록 안에서만 `white-space:normal`로
되돌려 칩이 여러 줄로 쌓이게 했다(칩 하나하나는 그대로 nowrap). 칩 HTML은 한 번만 만들어 칸과
이름 아래 줄이 같은 값을 쓴다 — 한쪽만 고쳐 두 표기가 어긋나는 일이 없게.
결과: 앱에서 표 가로 스크롤이 **완전히 사라졌다**(336/336). 관리자 화면은 5칸 그대로이고
이름 아래 줄은 안 보인다(1109/1157, 콘솔 에러 0).

### 3-1-36. 설정·정산 화이트 UI + 사이드바 화이트 전환, 휴일 버튼 줄바꿈 수정 (2026-12-25)
근거: 설정·정산 UI 개발요청서 PDF(77쪽 중 03~06쪽이 시안, 07~77쪽은 부록, **2026-12-26 삭제됨**). 요청은 둘 — ① 설정·정산 두 화면에 화이트 스타일, ② 휴일 유형 버튼 줄바꿈 수정
및 **먼저 확인할 3건 보고**(고치지 말고 재현·원인부터). 배치·조작 순서·문구·입력값·저장 시점·
계정 권한·정산 계산은 건드리지 않았고, 예시값과 체크 상태도 운영 데이터에 넣지 않았다.

- **`static/css/white-ui.css` 신설** — 팔레트를 `:root`가 아니라 **`body.ui-white` 안에만** 두고
  이 파일을 설정·정산 두 템플릿에서만 불러온다. 요청서의 "다른 화면에 영향을 주지 않도록"을
  구조로 보장하는 쪽이 확실해서다. 지정된 7색(바탕 #F4F7FC · 카드 #FFFFFF · 제목 #101B30 ·
  보조 #51637E · 주요 버튼 #1857DF · 카드 테두리 #DBE5F0 · 입력 테두리 #C7D4E6)을 그대로 쓰고,
  요청서에 값이 없는 것(`--text-muted`/`--surface-up`/버튼 hover)만 같은 계열로 보완해 파일에
  주석으로 적어 뒀다. 주요 버튼은 흰 글자·불투명 배경이고 hover는 **어둡게**(#1246B4) 잡았다 —
  기존처럼 밝아지면 흰 글자 대비가 떨어진다.
- **사이드바는 전 화면 화이트로 전환(사용자 결정)** — 시안 4장이 모두 사이드바까지 흰색인데
  요청서 본문은 "설정과 정산에만"이라 충돌이 있었다. 두 화면에서만 바꾸면 메뉴를 옮길 때마다
  색이 뒤집혀 보여, 확인 후 `:root`의 `--sb-*`를 흰 테마로 바꿨다(기존 다크 네이비 #1A2C50).
  **다크 배경을 전제로 하드코딩돼 있던 4곳**이 흰 바탕에서 깨져서 함께 고쳤다 —
  `.user-name`(#F1F5F9, 흰 글자라 안 보임), `.nav-item:hover`/`.logout-btn:hover`
  (`rgba(255,255,255,.08)`, 흰 바탕에선 아무 변화 없음), 로고 뒤 흰 상자(테두리로 대체).
  활성 메뉴는 `--sb-active-bg`를 반투명에서 단색 #1857DF로 바꾸고 글자를 흰색으로 했다.
  템플릿 중 사이드바 스타일을 따로 건드리는 곳은 `dashboard.html`의 `.mobile-menu-btn` 하나뿐이고
  (헤더 버튼), 흰 헤더 위에서 오히려 대비가 좋아졌다.
- **휴일 유형 버튼(`.type-tab`)** — 원인은 테마가 아니라 레이아웃이다. 이 버튼은 flex 항목인데
  `flex-shrink:1`이라 자리가 모자라면 줄어들고 `white-space:normal`이라 글자가 접힌다. 그래서
  폭이 몇 px만 모자라도 **마지막 글자만** 다음 줄로 내려간다(제보 증상과 일치).
  `white-space:nowrap` + `flex:none`(버튼과 `.type-tabs` 묶음 양쪽)으로 막았고, 색은 요청서대로
  공휴일 #164CCC/#EAF1FF · 임시휴관 #8D4C09/#FFF3DF.
  **macOS 1,536px에서는 재현되지 않는다** — 설정 본문이 `max-width:860px`라 뷰포트와 무관하게
  툴바가 762px로 고정되고, 그 폭에서는 macOS 한글 폰트가 충분히 좁다. 글자를 2px 키워 같은 압박을
  만들면 즉시 두 줄(높이 31→50)이 되는 것으로 메커니즘을 확인했고, 수정 후에는 같은 조건에서도
  한 줄을 유지한다. 제보 환경이 Windows 계열이면 기본 한글 폰트가 더 넓어 그대로 재현될 조건이다.
  420~1,536px 전 구간에서 날짜·이름 입력칸과 겹치지 않고 가로 스크롤도 없다.
- **정산 내역** — 월별 표를 제목과 함께 흰 카드로 묶었다(시안 06쪽). 지급 요약 3개, 표 7열,
  조회 전용 성격은 그대로이고 필터·상세 버튼은 추가하지 않았다.

**먼저 확인할 3건 — 보고용 결론(고치지 않음)**
1. **주소와 공지 메모가 같게 보임 — 코드 문제 아님.** 매퍼는 `gym_address`/`notice`를 각각
   따로 매핑하고 화면도 따로 바인딩한다. 로컬에서 두 칸에 서로 다른 값을 넣어 저장→재조회→DB를
   직접 확인하는 왕복 시험을 돌렸고 끝까지 섞이지 않았다. 제보 환경의 **두 컬럼에 실제로 같은
   문자열이 들어 있을 가능성**이 높다(공지 문구를 주소 칸에 입력한 경우 등). 운영 데이터는
   지시대로 건드리지 않았다.
2. **새 계정 아이디가 미리 채워짐 — 브라우저 자동완성.** `#newAccUsername`(text) 바로 뒤에
   `#newAccPassword`(password)가 오는데 이 페이지에는 `autocomplete` 속성이 **하나도 없다**.
   크롬은 이 조합을 로그인 양식으로 보고 같은 출처에 저장된 아이디를 채운다. 관리자가 방금 이
   사이트에 로그인했다면 그 아이디가 들어간다. 계정 생성 양식과 비밀번호 변경 양식이 서로 값을
   주고받는 코드는 없다(둘 다 자동완성의 같은 표적일 뿐).
3. **잠금 목록과 왼쪽 메뉴의 차이 — 명칭 차이 + 잠금 대상 누락 둘 다 있다.**
   - `messages`(잠금 목록 라벨 "공지/이벤트 발송")는 사이드바에서 `inbox`와 **한 항목('쪽지')을
     공유**한다(`sidebar.html`이 두 키 모두에 같은 메뉴를 활성화). 그래서 같은 이름이 왼쪽에 없다.
   - `gym-requests`(헬스장 가입 승인)와 `lockers`(라커 관리)는 `LockableCategories`에 **아예
     없다.** 잠글 수 없을 뿐 아니라 `LockedCategoryInterceptor`가 카테고리를 못 찾아 그대로
     통과시키므로 **직원(employee) 계정도 이 두 화면을 볼 수 있다.** 정책상 의도인지 누락인지는
     판단이 필요해 지시대로 메뉴 추가나 잠금 범위 변경은 하지 않았다.

### 3-1-37. ZZ99 지점을 LF01로 통합 — 로컬 전용 (2026-12-26)
로컬에 테스트 지점이 둘(LF01 = 회원 1·트레이너 1의 빈 껍데기, ZZ99 = MAK 637명 합성 데이터)로
갈려 있어 화면을 볼 때마다 지점을 갈아타야 했다. **ZZ99 데이터를 전부 LF01(gym_id=1)로 옮기고
ZZ99 지점 행을 없앴다.** 기존 LF01 데이터는 지우되 `test_trainer`만 남겼다(사용자 지시).
**운영에는 ZZ99 지점 자체가 없으므로 이 작업에 대응하는 운영 적용분이 없다** — 로컬 `linkfit`
전용이고, 운영의 LF01(실제 본점)은 전혀 건드리지 않았다.

- **순서가 중요하다 — LF01 삭제가 먼저, ZZ99 이동이 나중.** `crm_daily_stats`의 PK가
  `(gym_id, stat_date)`인데 두 지점이 12-23·24·25 세 날짜를 공유해서, 이동부터 하면 PK 충돌로
  멈춘다. 같은 이유로 `crm_users(gym_id, username)`의 `admin`과 `gym_setting(gym_id)`도
  충돌하므로 **ZZ99 쪽 중복 행(admin·gym_setting)을 먼저 지우고** 나머지를 옮겼다.
  남긴 쪽은 LF01의 것 — 로그인이 `LF01 / admin / admin1234` 그대로 유지된다.
- 영향 범위는 손으로 적지 않고 `information_schema`에서 뽑았다 — `gym_id`를 가진 테이블 42개,
  사용자를 참조하는 varchar 컬럼 87곳. **`char(36)`인 `trainer_id`/`assigned_to`는 제외했다**
  (그건 `users.user_id`가 아니라 `crm_users.id`를 담는다).
- **삭제 대상 사용자는 `user_gym`에서 뽑았다** — `jisoo_kim` 외에 `users` 행이 없는 **고아
  `user_gym` 4건**이 LF01에 남아 있었고 같이 정리됐다.
- **임시 테이블로 `IN (SELECT ...)`를 쓰면 콜레이션 충돌로 멈춘다.** 임시 테이블은 DB 기본
  `utf8mb4_uca1400_ai_ci`로 생기는데 `message_reports.reporter_id` 등 일부 컬럼이
  `utf8mb4_unicode_ci`라 `Illegal mix of collations`가 났다(실제로 47행에서 중단됨).
  대상이 5건뿐이라 **리터럴 `IN ('a','b',...)`로 바꿔** 해결했다 — 문자열 리터럴은 비교 대상
  컬럼의 콜레이션을 따라가므로 이 문제가 없다.
- **결과(검증)**: LF01 = 회원 637 + 트레이너 6(ZZ99 5명 + `test_trainer`).
  `gym_id=113` 잔여 0건, `jisoo_kim` 참조 0건. ZZ99 적재 당시 교차검증 수치가 그대로다 —
  membership/sale/crm_sales 각 2,264, attendance 6,829, trainer_schedules 3,127,
  class_session(OT) 271, consult 373, product 45, PT 보유 219, 담당배정 drift 0.
  `LF01 / admin`으로 실제 로그인해 대시보드·회원·PT·수업·재등록·매출·리포트 전부 200,
  리포트는 기준일 2026-12-23에서 대면 예정 48건·승인 회원 643·만료 대상 32로 기존과 동일.
  작업 전 전체 백업을 워크스페이스 루트에 떴다(`linkfit_backup_before_merge_20261226_013359.sql`, **2026-12-26 삭제됨** — 로컬 전용 작업이라 백업도 함께 정리).

**⚠️ ZZ99 시드 스크립트는 이제 그대로 재실행할 수 없다.** `docs/seed-local/`의 스크립트가
`SELECT id FROM gym WHERE branch_code='ZZ99'`로 지점을 찾는데 그 행이 없어져서 바로 죽는다
(`zz99_lessons_seed.py:63`). 다시 적재해야 하면 **지점 조회를 `LF01`로 바꾸고, 맨 앞의 정리
DELETE가 `gym_id=@gym` 범위를 지운다는 점을 반드시 확인할 것** — 지금은 그 범위가 곧 LF01
전체라서, 손대지 않으면 `test_trainer`를 포함한 LF01 데이터를 통째로 날린다.
사용자 ID 접두어(`zz99_m####`/`zz99_t0#`)는 그대로 뒀다 — 식별자일 뿐이고, 정리 DELETE를
`user_id LIKE 'zz99\_%'`로 좁힐 수 있는 유일한 수단이기도 하다.

### 3-1-38. 운영 배포 — 설정·정산 화이트 UI + ClassSession.trainerId 수정 + 세일즈 사유 줄바꿈 (2026-12-26)
`7c0956c`(3-1-34 배포 기록) 이후의 `c38e1da`·`d2f26bd`·`8a912e2`·`8bdf576`를 운영에 반영했다.
실제로 운영 동작에 영향을 주는 건 **`ClassSession.trainerId`를 Long→String으로 고친 것**
(3-1-35, 트레이너가 지정된 수업을 하나라도 만들면 `GET /api/classes`가 500이던 잠복 버그)과
**설정·정산 화이트 UI + 사이드바 화이트 전환**(3-1-36), 그리고 **앱 리포트의 세일즈 사유
줄바꿈**(3-1-35 말미)이다. `8bdf576`(ZZ99→LF01 로컬 통합)은 `docs/seed-local`과 CLAUDE.md
문서뿐이라 운영 jar에 영향이 없다.

- **스키마 변경 없는 jar 단독 배포** — 네 커밋이 건드린 파일에 마이그레이션이 하나도 없다
  (3-1-34처럼 "SQL 먼저" 순서가 필요 없는 경우). 배포 전 `git diff --name-only`로 .sql이
  0건인 것을 확인했다.
- 기존 운영 jar(sha256 `0faba395…fde00`, 12-25 12:27 = 3-1-34 배포본)를 날짜 접미사로 백업
  (위치·명명은 3-1-27과 동일, 51,799,193 bytes) 후 교체. **로컬 빌드와 배포본 sha256 일치**
  (`26e1af8e…b6dbc` — 업로드 직후·교체 후 라이브 jar 모두 동일 확인),
  `Started LinkFitAdminApplication in 7.401 seconds`, 기동 후 ERROR 0건. 되돌리려면 그 백업을
  제자리에 복사하고 재시작하면 된다(DB 변경이 없어 롤백에 조건 없음).
- jar 안의 리소스를 직접 열어 반영 확인: `ClassSession.class`의 `trainerId`가
  `java.lang.String`(`javap -p`로 확인), `white-ui.css`와 `settlement.html`/`settings.html`
  포함. 배포 전 운영 jar는 같은 필드가 `Long`이었다(sha256이 달라 서로 다른 빌드임도 확인).
- 검증: `/login` 200(제목 `LinkOnFit Admin`), `/dashboard`·`/members`·`/report-preview`·
  `/api/report-preview` 비로그인 302, `/report-preview/app` 토큰 없음 → `?reportAppError=앱
  인증 정보가 없습니다`로 거절. **운영 관리자 세션으로 화면을 직접 열지는 않았다**(실데이터
  노출 회피, 3-1-34와 동일 원칙) — 화면 동작은 로컬 LF01(구 ZZ99 합성 데이터)에서 끝냈다.

### 3-1-39. 운영 데이터 보정 — 트레이너 seo·test_trainer의 `crm_users` 누락 (2026-12-26)
LF01 `seo` 계정으로 앱 트레이너 모드 → 내 리포트를 열면 "권한이 없다"로 막혔다.
- **원인**: 리포트 입구(`ReportAppBridgeController`)는 `crm_users.app_user_id`로 활성 trainer 행을
  찾는데, 운영에 `seo`·`test_trainer` 행이 **아예 없었다**. 두 계정은 앱에서 `users.role=TRAINER`이고
  LF01 승인 상태지만, 트레이너 등록(`MyBatisStaffService.promoteToTrainer`, `crm_users`를 함께
  만든다)을 거치지 않고 role만 바뀐 것으로 보인다. 같은 지점의 나머지 트레이너 3명(`kkk0817`,
  `mingyu990817`, `powertall134`)은 정상 연결이었다. 이 상태에서는 리포트뿐 아니라 **CRM 트레이너
  로그인도 안 된다**.
- **관리자 화면으로는 못 고친다** — 트레이너 등록 후보(`member-candidates`)가 이미 TRAINER인 계정을
  빼고 보여준다. 권한 회수 후 재등록은 담당 회원 연결 등에 다른 영향이 있어 쓰지 않았다.
- **조치(운영 DB, 사용자 승인)**: `crm_users`에 두 행만 INSERT. `promoteToTrainer`와 같은 모양 —
  `gym_id`=LF01, `app_user_id`=`users.user_id`, `username`=이메일(없으면 user_id),
  `password_hash`=`user_auth`(EMAIL) 해시, `role='trainer'`, `work_status='ACTIVE'`, `is_active=1`,
  `must_change_password=0`, `hire_date`=`DATE(users.created_at)`. "LF01 승인 TRAINER + 연결 행 없음 +
  (gym_id, username) 미중복"일 때만 넣는 조건이라 재실행해도 중복되지 않는다. 기존 행 수정·삭제 없음.
- **결과**: 2행 INSERT·COMMIT, 두 계정 모두 LF01 / trainer / ACTIVE / 활성 확인. 운영 토큰을 만들 수
  없어 앱 화면은 확인하지 못했다(로컬에서는 같은 행을 넣은 뒤 seo 리포트가 실제로 열림).
- 같은 날 앱도 고쳤다 — 리포트가 거절되면 고정 문구 대신 서버가 보낸 `reportAppError` 사유를 그대로
  보여준다(lof-front `trainer_report_page.dart`). 이번처럼 "권한 없음"만 보고 원인을 추측할 일이 줄어든다.
- **다음에 같은 증상이면**: 해당 트레이너의 `crm_users` 행(`app_user_id`, `role`, `is_active`)부터
  확인할 것. TRAINER인데 행이 없는 계정은 아래로 찾는다.
  `SELECT u.user_id FROM users u JOIN user_gym ug ON ug.user_id=u.user_id WHERE u.role='TRAINER'
  AND NOT EXISTS (SELECT 1 FROM crm_users c WHERE c.app_user_id=u.user_id AND c.role='trainer' AND c.is_active=1);`

### 3-1-40. 운영 LF01 초기화 — 로컬 LF01(구 ZZ99 합성 데이터)로 교체 (2026-12-27)
운영 LF01에 쌓여 있던 테스트 계정을 지우고, 로컬 LF01의 합성 데이터(3-1-31·3-1-35·3-1-37)를
그대로 올렸다. **사용자 승인 작업**(운영 대량 DELETE/INSERT). **이 시점부터 운영 LF01의 회원 수·
매출·리포트는 대부분 합성 데이터다** — 실매출·정산을 볼 때는 `zz99_` 계정을 빼고 볼 것.

- **남긴 계정 4개**: `seo`·`test_trainer`(트레이너), `seo1`·`k970602m`(회원). 운동 기록·이용권 등
  계정 데이터는 반영 전과 같다. 이 넷이 지운 계정과 주고받은 쪽지·상호작용은 지워도 된다는 지시였다.
- **지운 것**: 위 4개를 뺀 LF01 소속 계정 57개와 그 데이터. 다른 지점에도 속한 계정 2개는 계정을
  지우지 않고 **LF01 `user_gym` 행과 LF01 `crm_users` 행만** 지웠다. LF01 관리자 CRM 계정은 그대로다.
- **삭제 순서**: FK가 RESTRICT/SET NULL이거나 FK가 없는 테이블(`app_feedback`, `onepoint_requests`,
  `personal_records`, `schedules`, `trainer_review_likes`, `sale`, `consult`, `trainer_schedules`,
  `crm_*`, `member_tickets`, `ticket_logs`, `user_gym` 등)과 기록 id로 이어진 행(`record_comment`,
  `trainer_comment`, `exercise_stamp`, `feedback_request` 등)을 먼저 명시적으로 지우고, 마지막에
  `users`를 지워 나머지는 CASCADE로 정리했다.
- **넣은 것**: 23개 테이블, 31,430행. id는 운영 최댓값 바로 위로 다시 매기고 참조 컬럼
  (`chat_message.conversation_id`, `class_attendee.class_session_id`,
  `routine_target_members.routine_id`, `membership/sale.product_id`,
  `exercise_records.recommended_routine_id`)도 함께 바꿨다. `crm_member_notes.author_id`는 NULL
  (로컬 crm_users id가 운영에 없다). 운영에만 있는 `users.grade`는 기본값(`BASIC`)에 맡겼다.
  **id는 INSERT…SELECT 안에서 계산했다** — 넣은 뒤 UPDATE로 다시 매기면 `ON UPDATE
  CURRENT_TIMESTAMP` 때문에 `updated_at`이 전부 바뀐다(시험 실행에서 실제로 겪음).
- **절차**: 운영 전체 백업 → 같은 스크립트를 트랜잭션 + ROLLBACK으로 시험 실행 → 결과 확인 뒤
  COMMIT 실행. 시험 실행과 COMMIT 결과가 같았다. 백업 파일은 운영 서버 DB 백업 디렉터리의
  `linkfit_before_lf01_reset_20261227_003553.sql.gz` — 되돌릴 때 필요하니 지우지 말 것.
- **결과(COMMIT 뒤 새 세션에서 다시 조회)**: LF01 회원 639(합성 637 + 2) · 트레이너 7(합성 5 + 2),
  회원관리 합계 646, 대시보드 회원 639, LF01 매출 2,310건, 합성 계정 매출 832,619,000원,
  지운 계정의 흔적 0건.
- **의도적으로 남긴 것**: `settlement_ledger` 행(정산 배치 항목이 RESTRICT FK로 붙어 있음),
  `backup_*` 테이블, 원래 있던 고아 행 — 회원이 비어 있는 LF01 매출 36건(20,799,000원)은 그대로
  LF01 매출에 잡힌다. `record_comment` 고아 5건, `trainer_exercise_feedbacks` 고아 4건도 기존 것.
- **보안 주의**: 합성 트레이너 `zz99_t01`~`t05`는 `user_auth`를 로컬 그대로 복사해 로컬과 같은
  비밀번호로 운영 관리자페이지에 로그인된다. 역할 기반 인가가 없어(알려진 이슈 2) 로그인하면 전
  화면이 열린다 — 실사용 전환 전에 비밀번호를 바꾸거나 계정을 비활성화할 것.
- **반영 전에 55명으로 보였던 이유**: 그때는 ROLLBACK 시험 실행만 끝난 상태였다.

### 3-1-41. MAK 리포트 개편 — 결정 D1~D7, 대면 및 TM 기록·업무 보고 (2026-12-28)
근거: MAK 관리자 리포트 검수 PDF(21쪽)와 눌러보는 시안 HTML(워크스페이스 루트). 결정 회신은
`링크온핏_MAK_리포트개편_결정요청_20261227.md`. **전부 로컬 검증까지, 운영 미배포.**

**결정 사항**(사용자 확인)
- D1 월간 = 그달 1일~말일 + 다음 달 1~15일 명부(상담 후보 숫자에는 넣지 않음).
- D2 주간 = 일요일~토요일. 범위 계산은 `ReportPreviewService.Ranges` 한 곳(`ReportPreviewRangeTest`).
- D3 PT 임박 = 지금 기준 유지. D4 부가상품만 남은 회원 = 포함 + '부가상품만' 표기.
- D5 상담 결과 '거절' = 후보에서 숨기지 않고 '최근 거절' 표시만.
- D6 대면·TM 기록 = 새 테이블 + 상담 관리(/consults) 목록에도 함께 표시.
- D7 화이트 = 시안 값으로 통일(리포트·설정/정산 `white-ui.css`·사이드바 선택색 #1954D4).

**대면 및 TM 기록(p19·p20)** — `report_contact_logs` 하나만 쓴다(원천 테이블 무변경).
운영 적용 SQL: `PROD_DEPLOY_20261228_report_contact_logs.sql`(2026-12-28 운영 적용 완료 — 3-1-42, 파일은 2027-01-01 삭제·git 히스토리에 있음).
- 결과 `PROGRESS`(상담 진행)/`RECALL`(재연락 요청)/`ABSENT`(부재, **TM만**)/`REJECTED`(거절, 다음
  연락일을 버린다). 다음 연락일 ≥ 상담일. 검증은 `ReportContactLogService`(테스트 12건).
- **같은 저장 요청은 한 건만 남는다** — 화면이 '기록하기'마다 `requestKey`(UUID)를 만들어 보내고,
  `(gym_id, request_key)` 유니크로 막는다. 이미 있는 키면 새로 쓰지 않고 그 기록을 `duplicate=true`로
  돌려준다(동시 요청의 유니크 충돌도 같은 응답). 키는 저장에 **성공해야** 새로 만든다 — 응답을 못 받아
  다시 눌러도 같은 키다. 키가 없는 요청(배포 전에 열어 둔 화면)은 예전처럼 저장한다.
  검증: 순차 2회·동시 5회 모두 1행, 브라우저에서 첫 응답을 끊고 재시도해도 1행.
- **작성은 담당 트레이너만**: 앱 세션은 토큰의 trainerId로만 저장(본문 값 무시), 관리자 세션은
  앱 미리보기에서만 본문 trainerId를 쓴다. 어느 쪽이든 `trainer_members` 담당이 아니면 거절.
- `ReportScopeInterceptor`는 `/api/report-preview/contacts`(저장·회원별 이력)만 앱에 연다.
  관리자 업무 보고 `/contacts/report`는 앱 세션에서 403.
- 재연락 명단은 **회원별 가장 최근 기록**(상담일 → id 순)이 다음 연락일이 있거나 재연락 요청일 때만,
  회원당 한 줄. 부재는 거절로 보지 않는다. 업무 보고는 한 번에 최대 500건.
- 리포트 응답 `contactLatest`(회원별 최근 1건)로 후보 명단에 '최근 거절'/'재연락 MM.DD'/'상담 MM.DD'를 얹는다.
- 상담 관리 목록은 `ConsultMapper`의 UNION으로 합친다(`source='CONTACT'`, 보기 전용 — 삭제 버튼 없음).
  상단 신규/기존 통계(`countStats`)는 consult만 센다. **CONTACT 행의 id는 consult id와 별개라
  삭제·수정 API에 넘기지 말 것.**

### 3-1-42. 운영 배포 — MAK 리포트 개편 전체 + 대면·TM 기록 (2026-12-28)
`26e1af8e`(12-26, 3-1-38 배포본) 이후 lof-admin 10개 커밋(`da71f83` ~ `260e5e9`)을 운영에 반영했다.
3-1-41의 결정 D1~D7, 대면 및 TM 기록·업무 보고·상담 관리 합치기, 같은 저장 요청 한 건 처리가 전부 들어간다.
- **SQL 먼저**: `docs/sql/PROD_DEPLOY_20261228_report_contact_logs.sql`을 운영 DB에 2회 연속 실행
  (재실행 무변경 확인). `report_contact_logs` 13개 컬럼, 인덱스 5개(`uq_rcl_request` 유니크 포함), 0행.
  순수 추가라 백업 없이 적용했다(3-1-32와 같은 판단).
- **jar**: 기존 것을 `lof-admin.jar.bak_20261228_002321`로 백업 후 교체. 로컬 빌드·업로드·라이브 jar
  sha256 일치(`5a2ef44e…`), `Started LinkFitAdminApplication in 7.585 seconds`, 재시작 후 약 1분 뒤까지
  ERROR 0건. jar 안 `ReportContactLogMapper.xml`에 `request_key` 포함 확인.
- 검증: 서버 안 `/login` 200, `/report-preview`·`/api/report-preview/contacts` 비로그인 302,
  공인 도메인 `/login` 200, `/report-preview/app` 토큰 없음 → `reportAppError` 안내로 리다이렉트.
  **운영 관리자 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬 LF01에서 검증.
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작. 새 테이블은 남겨 둬도 무해(구버전은 읽지 않는다).
- 원격 실행은 스크립트를 `scp`로 올리고 `ssh -t ... "bash 파일"`로 돌렸다 — sudo가 터미널을 요구해
  `-t` 없이 실행하면 sudo 단계가 전부 실패한다. 비밀번호는 expect 출력에서 가렸고 사용 후 파일을 지웠다.
- 배포 전 점검에서 `lof-potal`이 `inactive`로 나왔는데 **장애가 아니다** — 운영 포털의 유닛 이름은
  `potal.service`(`/opt/potal/potal.jar`, 17580)이고, `lof-potal.service`는 12-02에 잘못 만든 중복 유닛이라
  12-06에 지웠다(lof-potal README '운영 서버 실제 구성' 참고). 포털을 볼 때는 `systemctl status potal`.

### 3-1-43. 회원 상세 — 앞 회원 정보가 남던 문제·조회 실패가 0원으로 보이던 문제 (2026-12-28)
웹 CRM 화이트 개편 자료(웹 01 2쪽 02·04, 웹 02 11·17~28번)가 확인을 요청한 버그 2건. `members.html`만 고쳤다.
- **앞 회원 정보가 남음**: 창을 닫아도 이용권 캐시(`detailMembershipCache`)와 헤더를 비우지 않았고, 열 때 응답 전에
  상품 탭을 먼저 그려서 **B를 여는 동안 A의 상품·결제액·만료가 보였다.** 요청 순서 보장도 없어 A를 열자마자 B를
  열면 늦게 온 A 응답이 B를 덮을 수 있었다.
  → `resetDetailView()`로 열 때·닫을 때 전부 비우고 '불러오는 중'을 표시. `detailSeq`(요청 세대)를 열기·닫기마다
  올리고, 응답이 왔을 때 세대가 바뀌었으면 버린다(상세·이용권·메모·티켓·쪽지 조회 공통).
- **조회 실패가 빈 이름·0원으로 보임**: 실패 처리가 없어 로그인 만료(로그인 페이지 HTML이 200으로 옴)나 서버 오류 때
  `res.json()`에서 멈추고 기본값 `0원`이 남았다 — 실제 0원과 구별이 안 됐다.
  → `fetchDetailJson()`이 로그인 만료(401·로그인으로 리다이렉트·JSON 아닌 응답)와 서버 오류를 구분하고, 창 위에
  안내 줄(`#dmLoadError`)을 띄운다 — 만료면 '로그인', 그 외는 '다시 시도'. 결제 이력이 없으면 `0원` 대신 '이력 없음'.
  이용권 응답 전에는 '이용중인 상품이 없습니다' 대신 '불러오는 중'(`detailMembershipLoaded`).
- **방문 횟수·최근 방문은 원래 채우는 코드가 없었다** — 화면 기본값 `0회`가 항상 보였다. 가짜 0을 지우고 `-`로 둔다
  (실제 값을 채우는 건 별도 작업).
- `openId` 자동 열기를 `DOMContentLoaded` 뒤로 옮겼다 — 스크립트 아래쪽 `let`(이용권 캐시 등)을 초기화 전에 건드리면
  TDZ 오류로 멈춘다(3-1-18과 같은 함정).
- 검증(로컬 17593, headless Chrome): A 확인 후 B를 2초 지연시켜 열면 대기 중 화면에 A 값 0건(이름 '불러오는 중…', 결제액 `-`,
  상품 '불러오는 중...'). A를 2.5초 지연시켜 열고 바로 B를 열면 최종 화면이 B(이름·결제액·상품 모두). 500 응답 → 안내 줄 +
  '다시 시도' → 누르면 정상 로드. 쿠키 삭제 → '로그인이 만료되었습니다' + '로그인'. 이용권 없는 회원 → '이력 없음'.
  `?openId=…&embed=1`, `&tab=msg` 진입 정상. 콘솔 오류 0건, `./gradlew test` 통과. 운영 미배포.

### 3-1-44. 운영 배포 — 회원 상세 버그 2건 (2026-12-28 01:22)
3-1-43(`b151675`)을 운영에 반영했다. 직전 운영본(3-1-42, `5a2ef44e`) 대비 실행 코드 변경은 `members.html` 한 파일뿐이라
**DB 작업 없는 jar 단독 배포**다.
- 기존 jar를 `lof-admin.jar.bak_20261228_012221`로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`3100c2fe…`),
  `Started LinkFitAdminApplication in 7.496 seconds`, 재시작 직후와 약 1분 뒤 ERROR 0건. jar 안 `members.html`에
  `detailSeq` 포함 확인.
- 검증: 서버 안 `/login` 200, `/members`·`/api/members/x` 비로그인 302, 공인 도메인 `/login` 200.
  **운영 관리자 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-43).
- 배포 전 점검에서 lof-admin·lof-backend·`potal`·linkonfit 네 서비스 모두 active(포털은 `potal.service`, 3-1-42 참고).
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(DB 변경이 없어 조건 없음).

### 3-1-45. 웹 CRM 화이트 개편 — 결정 권장안 반영 (2026-12-28)
근거: 웹 CRM 화이트 개편 자료(안건 W01~W12, 웹 02 비교 시안 96장, 웹 04 글자 규격)와 개발요건 검토 문서
(`링크온핏_웹CRM_화이트개편_개발요건검토_20261228.md`, 워크스페이스 루트)의 결정 1~4 권장안. **화면(CSS·템플릿)만 바꿨고
API·저장 값·계산·권한은 그대로다.** 결정 5(잠금 카테고리 범위)는 권장안이 없어 손대지 않았다. 운영 미배포.

- **공통 색(W12, 결정 4)** — `common.css :root`를 시안 값으로 교체(`--bg #F4F7FC`, `--text-primary #101B30`,
  `--text-secondary #51637E`, `--accent #1857DF`, `--border #DBE5F0`, 신규 `--accent-text #154DD2`·`--input-border #C7D4E6`).
  `white-ui.css`의 `body.ui-white` 팔레트는 이제 공통과 같아 비웠다. **`report-preview.html`은 손대지 않았다** —
  MAK D7(3-1-41)로 정한 #1954D4 계열을 그대로 쓴다.
- **등급 색 통일** — 6개 화면이 서로 다른 등급 색을 쓰던 것을 `--tier-*` 4색(BASIC #62708A / LIGHT #7154BC /
  REGULAR #1857DF / INTENSIVE #087863)과 `.badge-tier-*`로 모았다(재등록·피드백·출석·PT·트레이너·매출 차트).
- **사이드바 구역(W05)** — 라벨을 회원 · 등록 / 출석 관리 / 상품 · 구독 · 시설 / 상담 · 소통 / 직원 · 매출 · 정산 / 환경 설정으로,
  옅은 띠(12/800)로 묶었다. '리포팅 미리보기'는 직원·매출·정산에 둔다(결정 2).
- **필터 줄(W08)** — 날짜칸이 `.form-input`의 `width:100%`를 물려받아 검색줄이 접히던 것이 원인. `.search-bar` 안
  날짜칸을 148px 고정, 버튼·셀렉트는 줄바꿈 금지.
- **회원 상세 상품 탭(W01·W03, 결정 1)** — 카드 목록 → 표. 이용중: 상품명 | 시작일 | 만료일(파랑 굵게 + D-n, PT만이면
  '잔여 N회 · 횟수제') | 금액(묶음 합, 할인·미납 줄). 지난 상품: 결제일 | 상품명 | 결제수단 | 납부액(17/800).
  **패키지는 한 줄이고, 줄을 누르면 구성품별 기간과 관리 버튼(기간 연장·단축 / 회원권 양도 / 상품 회수)이 펼쳐진다** —
  버튼은 기존 `promptAdjustPeriod`·`openTransferModal`·`deleteEntireProduct`·`deleteMembership`을 그대로 부른다.
  만료일은 기간제 구성품 기준(PT의 10년 뒤 날짜는 대표 만료일에서 뺀다, 3-1-23과 같은 이유).
  KPI '총 결제 금액'만 파란 면 + 흰 24/800.
- **금액 입력 구분(W02)** — 자동 금액 회색, 할인 청록(입력 시 칸도 청록), 납부액 파랑 16/800. **할인 후 금액보다 적게
  내면 칸이 주황으로 바뀌고 '미납 N원으로 표시됩니다' 안내가 뜬다**(`updateAmountState(prefix)`, 상품구매·개별 부여 공통).
  계산·저장 값은 그대로다. 섹션 제목(`.ms-sec-title`)과 필수 표시 빨간 `*`.
- **PT 표시(W04)** — PT 양도를 주황 상자로(잔여 전체가 넘어간다는 문구 강조), 구매 PT 파랑 / 서비스 PT 청록.
- **설정 운영 시간(W09)** — 시간칸이 한국어 로캘에서 '오전 06:00'으로 그려져 **100px에서 분 자리가 잘리고 있었다** → 136px,
  흰 면 + 입력 테두리. 휴무 줄은 통째로 흐리게(opacity .4) 하던 것을 입력칸만 회색으로, 토요일은 기본색·일요일만 빨강.
- **정산(W11)** — 금액 3열 오른쪽 정렬, 지급액만 800, 조정액은 0이 아닐 때만 빨강, 상태 배지에 점(대기 주황 / 완료 초록),
  참고 상자는 연한 파랑 면.
- **작은 글자** — 웹 04에서 시안이 12px 미만으로 지정한 26곳은 6개 코드(T036·T040·T048·T076·T093·T267)이고 전부 11.4px
  이상(T093만 10px 숫자 배지). 이에 맞춰 글자를 담은 10px 요소를 11px로 올렸다(출석 요일, 쪽지 시각, 배지 등).
  숫자 배지(`.nav-badge`, `.inbox-cnt`)와 정렬 화살표는 시안과 같은 10px 유지. 회원 상세 요약줄은 T008 12/500·T009 12/700.
- 검증(로컬 17593, headless Chrome): 회원 상세 상품 표·펼침·지난 상품·일부 납부 안내·PT 양도 상자 스크린샷 확인,
  이력 없는 회원은 '이용중인 상품이 없습니다'/'지난 상품이 없습니다'. 설정·정산(정산 행은 응답 주입) 확인.
  1,440 / 1,229(125%) / 1,024(150%) 폭에서 주요 14개 화면 가로 스크롤 없음, 콘솔 오류 0건. `./gradlew test` 통과.
  150%에서 회원 목록 표의 이름·연락처 줄바꿈과 대시보드 '만료예정 회원' 제목 2줄은 이번 변경 전부터 있던 것.

### 3-1-46. 12-28 재검수 CRM 버그 2건 — 구독권 '전체' 0명, 오전 9시 전 기본 날짜 하루 전 (2026-12-29)
근거: `01_링크온핏_12월27일_회의록과_28일_재검수.pdf` 18쪽(CRM 01). 운영 미배포.
- **구독권 현황 '전체'가 0명**: `feedback.html` `loadSubs()`가 '전체'일 때 전 회원의 **첫 페이지 20명만** 받아
  화면에서 유료 등급을 걸렀다. 유료 회원이 첫 페이지에 없으면 사라지고 건수도 틀렸다(등급별 조회는 정상).
  → `MemberMapper` `commonWhere`에 `tier='PAID'`(LIGHT/REGULAR/INTENSIVE 전체)를 추가하고 '전체'는 이 값으로
  서버 페이징한다. 검증: 로컬 유료 회원 1명이 전체 첫 페이지 밖에 있는 상태에서 PAID total 1 = 등급별 합 1, 화면에 표시.
- **KST 0~9시에 기본 날짜가 어제**: `toISOString()`/`valueAsDate = new Date()`가 UTC 날짜를 쓴다. 로컬 자정으로
  만든 날짜(`new Date(y, m, 1)`)는 **시각과 무관하게** 전날이 된다(매출 화면의 '이번 달 1일'이 전월 말일로 갈 수 있었다).
  → `static/js/kst-date.js`의 `kstDate(d?)` 하나로 통일하고 8개 화면(members·attendance·feedback·revenue·staff·
  lockers·crm-sales·dashboard)에서 21곳을 교체. **화면에서 날짜 문자열을 만들 때는 이 함수만 쓸 것**
  (`report-preview.html`은 자체 KST 계산이 이미 있어 그대로 둠).
  검증: headless Chrome에서 시계를 00:01·08:30·23:59(KST)로 바꿔 상품 구매/개별 부여 시작일, 정지 관리 조회일,
  직원 수업 날짜, 매출 기간(12-01~당일)이 모두 당일 KST로 나오는 것 확인, 콘솔 오류 0. `./gradlew test` 통과.

### 3-1-47. 12-28 재검수 CRM 화면 보정 — 요청 크기·색 맞춤 (2026-12-29)
근거: `01_링크온핏_12월27일_회의록과_28일_재검수.pdf` 19~22쪽. 3-1-45(운영 미배포) 위에 값만 맞췄다. 운영 미배포.
- **W01** 지난 상품 납부액 17/800 #101F3C, 할인액 12/600 #17684F.
- **W02** 자동 금액 15/600 #4F6077, 할인 15/700 #086855, 실제 납부액 16/800 #1149BB(일부 납부 주황은 그대로).
- **W03** 이용중 상품 시작일 13.5/600(`.prod-start`), 만료일 13.5/800 #124BB5, 금액 16/800.
- **W04** PT 양도 창에 수신자 검색 전부터 '양도 대상 PT 잔여 — 구매 a회 + 서비스 b회, 총 N회'(`#transferPtTotal`,
  `detailMemberData` 값). 회원권 등 일반 양도 창에는 안 보인다.
- **W11** 정산 요약 제목 14/600, 표 머리글 14/700, 조정액 15/600(0이 아니면 빨강), 지급액 15/800, 상태 배지 12.5/700.
- **W05·W06·W08**은 추가 변경 없음 — 3-1-45 값이 요청과 같다(구역 띠 12/800 #274973, 등급 4색).
  W08 겹침은 3-1-45의 날짜칸 148px 고정으로 이미 해소: 1,536×864·1,280×720에서 만료 및 예정 회원 관리 조회줄
  겹침 0, 화면 밖 요소 0, '조회' 한 줄(33px), 가로 스크롤 없음.
- 검증(headless Chrome, 로컬 17593): 위 요소의 계산된 font-size/weight/color가 요청값과 일치, 콘솔 오류 0,
  정산은 응답 주입으로 확인. `./gradlew test` 통과.

### 3-1-48. 운영 배포 — CRM 버그 2건 + 화이트 개편·재검수 보정 (2026-12-29 00:32)
3-1-46(`dd1aaea`)·3-1-45·3-1-47(`3c57ac5`)을 운영에 반영했다. 직전 운영본(3-1-44, `3100c2fe`) 대비 바뀐 파일은 템플릿·CSS·
`static/js/kst-date.js`·`MemberMapper.xml`뿐이고 SQL·Java·설정 변경이 없어 **DB 작업 없는 jar 단독 배포**다.
- 기존 jar를 `lof-admin.jar.bak_20261229_003200`으로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`4c4b40d4…`),
  `Started LinkFitAdminApplication in 7.713 seconds`, 재시작 직후와 약 1분 뒤 ERROR 0건. jar 안 `members.html`에
  `transferPtTotal`, `MemberMapper.xml`에 `PAID` 포함 확인.
- 검증: 서버 안 `/login`·`/js/kst-date.js` 200, `/members`·`/feedback`·`/settlement`·`/api/members?tier=PAID` 비로그인 302,
  공인 도메인 `/login`·`/js/kst-date.js` 200. 네 서비스 모두 active.
  **운영 관리자 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-46·3-1-47).
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(DB 변경이 없어 조건 없음).

### 3-1-49. 12-28 재검수 리포트 3건 — 앱 월간 30일, 만료 탭 줄바꿈, 내부 표기 정리 (2026-12-29)
근거: `01_링크온핏_12월27일_회의록과_28일_재검수.pdf`. 운영 미배포.
- **앱 월간 = 선택일부터 30일(사용자 결정)** — CRM 월간은 그대로 D1(그달 1일~말일, 3-1-41).
  `Ranges.of(base, type, appView)`의 앱 월간만 `start=base, end=base+29일`. 다음 달 1~15일 명부는
  두 화면 모두 `base` 기준 다음 달 1~15일로 같다. 지난 만료(`past`)는 그달 1일~기준일 전날.
  `appView`는 `principal.isReportScope()`(앱 세션) 또는 `?app=1`(관리자의 앱 미리보기)일 때 켜진다 —
  화면은 `appMode`면 `&app=1`을 붙이고, 응답의 `appView`로 제목을 `12.29~1.27 (30일)`처럼 그린다.
  테스트: `ReportPreviewRangeTest`에 앱 월간 3건(12-29→01-27, 02-01→03-02, 일간·주간은 관리자와 동일).
- **앱 만료 탭 글자가 세로로 접힘** — `body.app .exp-bar .seg`가 `flex:1`로 남은 폭을 나눠 가져
  버튼이 좁아지면 글자가 한 자씩 내려갔다. 탭 줄을 한 줄 전체 폭으로 두고 버튼은 `nowrap`,
  넘치면 가로 스크롤(스크롤바 숨김), 안내 문구는 탭 아래 줄로 내렸다.
- **내부 표기 → 운영 문구** — 섹션 부제 `RPT_SALES_EXPECTED`→'담당자별 상담 대상',
  `trainer_schedules`→'PT·원포인트 일정', 'Batch 0'·테이블명·`user_profiles` 원본 표기 제거,
  "이 화면에 나올 수 없는 항목"→'아직 계산할 수 없는 항목'(사유는 테이블·API 이름 없이 운영 문구로,
  기술 메모는 `unavailableSections()` 주석으로 옮김). 저장 가능 여부 설명을 위·아래 모두
  'TODO 완료 표시(기준일별)와 대면 및 TM 기록만 저장됩니다'로 통일(이전엔 "쓰기를 하지 않습니다"와 충돌).
- 검증(로컬 17593, headless Chrome): API — 관리자 월간 12-01~12-31, 앱 월간 12-29~01-27(지난 만료
  12-01~12-28), 앱 주간 12-27~01-02. 앱 만료 탭 390px 한 줄(31px)·가로 스크롤 없음(390/390),
  360px은 탭 줄만 가로 스크롤, 확대 1.3배도 한 줄. 화면에 보이는 글자에 RPT_·trainer_schedules·
  Batch 0·user_profiles·report_* 0건, 콘솔 오류 0. `./gradlew test` 통과.

### 3-1-50. 운영 배포 — 리포트 재검수 3건 (2026-12-29 00:48)
3-1-49(`c0420b7`)를 운영에 반영했다. 직전 운영본(3-1-48, `4c4b40d4`) 대비 Java(`ReportPreviewService`·
`ReportPreviewApiController`)와 `report-preview.html`만 바뀌었고 SQL·설정 변경이 없어 **DB 작업 없는 jar 단독 배포**다.
- 기존 jar를 `lof-admin.jar.bak_20261229_004842`로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`8ccb8f9a…`),
  `Started LinkFitAdminApplication in 7.489 seconds`, 재시작 직후와 약 1분 뒤 ERROR 0건. jar 안 `report-preview.html`에
  '담당자별 상담 대상' 포함 확인.
- 검증: 서버 안 `/login` 200, `/report-preview`·`/api/report-preview`·`/report-preview?app=1` 비로그인 302,
  공인 도메인 `/login` 200, `/report-preview/app` 토큰 없음 → `reportAppError` 안내로 리다이렉트. 네 서비스 모두 active.
  **운영 관리자·트레이너 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-49).
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(DB 변경이 없어 조건 없음).

### 3-1-51. 12-28 재검수 — 리포트 PT 소진 예상 '약 N일 후' 먼저, 앱은 핵심 4칸 (2026-12-30)
근거: `01_링크온핏_12월27일_회의록과_28일_재검수.pdf` 12쪽. 운영 미배포.
- **표기**: PT 소진 예상 표의 '소진까지'가 `2.8 주 (약 20일)`로 주·개월이 먼저 보였다 → `**약 20일 후** (2.8주)`.
  원래 기간은 근거로 괄호에 남는다. 정렬과 '소진 임박' 판정은 서버가 반올림 전 값(`periodsLeft`)으로 그대로 한다.
  예상 세일즈 명단(`buildCandidates`)은 이미 '약 N일 후'였다.
- **앱(`?app=1`) 레이아웃 — 사용자 결정**: 7칸(650px)이라 390px에서 '소진까지'가 가로로 밀려나 처음 화면에 없었다(이전부터).
  앱에서는 **회원 · 잔여 횟수 · 소진까지 · 판정 4칸만** 남긴다 — 담당 트레이너는 늘 본인이라 `.col-owner`(3-1-33과 같은 처리),
  기간 내 사용·평균 사용은 `.col-pt-basis`로 숨긴다. 그래도 33px 넘쳐서 소진까지 칸의 괄호를 다음 줄로 내렸다(`.pt-left`).
  관리자 화면은 7칸 그대로.
- 검증(로컬 17593, headless Chrome): 관리자 1440 — 7칸, `약 3일 후 (0.1개월)`, 페이지 가로 스크롤 없음. 앱 390 — 4칸, 표 339 ≤ 영역 360,
  `약 6일 후` 아래 줄 `(0.2개월)`, 페이지 390/390. 콘솔 오류 0. `./gradlew test` 통과.

### 3-1-52. 운영 배포 — 리포트 PT 소진 표기·앱 4칸 (2026-12-30 21:44)
3-1-51(`c60e0bb`)을 운영에 반영했다. 직전 운영본(3-1-50, `8ccb8f9a`) 대비 바뀐 파일은 `report-preview.html` 하나라
**DB 작업 없는 jar 단독 배포**다.
- 기존 jar를 `lof-admin.jar.bak_20261230_214443`으로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`c92677ee…`),
  `Started LinkFitAdminApplication in 7.517 seconds`, 재시작 이후 ERROR 0건. jar 안 `report-preview.html`에 `col-pt-basis` 포함 확인.
- 1분 뒤 점검에서 로그 마지막 300줄에 ERROR 2건이 보였는데, 재접속해 확인하니 **둘 다 재시작 전(13:34)** 것이었다 —
  POST 전용 로그인 엔드포인트에 GET을 보낸 요청 한 건(3-1-34에 적은 스캐너 트래픽과 같은 꼴). 재시작(21:44) 이후는 0건.
- 검증: 서버 안 `/login` 200, `/report-preview`·`/api/report-preview`·`/report-preview?app=1` 비로그인 302, 공인 도메인 `/login` 200,
  `/report-preview/app` 토큰 없음 → `reportAppError` 안내로 리다이렉트. 네 서비스 모두 active.
  **운영 관리자·트레이너 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-51).
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(DB 변경이 없어 조건 없음).

### 3-1-53. 리포트 앱 PT 표 — 큰 글씨에서 '판정'이 잘림, 이름 아래 줄로 (2026-12-31)
12-31 재검수 확인에서, 앱(`?app=1`) PT 소진 예상 표가 큰 글씨(Android WebView 글자 확대 1.3배 흉내)에서 4칸도 402px라
390·360px 모두 '판정' 칸이 잘려 표를 옆으로 밀어야 보였다. 운영 미배포.
- **사용자 결정: 판정을 이름 아래로 내린다.** 앱에서는 판정 칸(`.col-pt-verdict`)을 숨기고 같은 배지를 회원 이름 아래
  `.pt-verdict-inline`으로 보인다 — 3-1-35의 세일즈 사유(`.reason-inline`)와 같은 방식. 배지 HTML은 한 번만 만들어 두 자리가 같은 값을 쓴다.
  관리자 화면은 7칸 그대로(이름 아래 줄은 숨김).
- 검증(로컬 17593, headless Chrome, 관리자 세션의 앱 미리보기): 390/360px × 보통/1.3배 네 조건 모두 3칸, 판정 배지가 이름 아래에 보임
  (390: 표 336 ≤ 360, 360·1.3배: 331/330으로 1px 차이 — 화면상 잘리는 글자 없음), 페이지 가로 스크롤 없음. 관리자 1440은 7칸·이름 아래 줄 0건.
  콘솔 오류 0. `./gradlew test` 통과.

### 3-1-54. 운영 배포 — 리포트 앱 PT 표 판정 이동 (2026-12-31 03:02)
3-1-53(`cf5c32d`)을 운영에 반영했다. 직전 운영본(3-1-52, `c92677ee`) 대비 바뀐 파일은 `report-preview.html` 하나라
**DB 작업 없는 jar 단독 배포**다.
- 기존 jar를 `lof-admin.jar.bak_20261231_030237`로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`e8985a8b…`),
  `Started LinkFitAdminApplication in 7.463 seconds`, 재시작 직후와 약 1분 뒤 ERROR 0건. jar 안 `report-preview.html`에 `pt-verdict-inline` 포함 확인.
- 검증: 서버 안 `/login` 200, `/report-preview`·`/api/report-preview`·`/report-preview?app=1` 비로그인 302, 공인 도메인 `/login` 200,
  `/report-preview/app` 토큰 없음 → `reportAppError` 안내로 리다이렉트. 네 서비스 모두 active.
  **운영 관리자·트레이너 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-53).
- 첫 시도는 비밀번호 불일치로 접속 자체가 거절돼 서버에 아무 변경이 없었다. 비밀번호 파일을 다시 받아 진행했다.
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(DB 변경이 없어 조건 없음).

### 3-1-55. 쪽지 발송 시 회원 앱 휴대폰 푸시 대기열 등록 (2026-12-31)
lof-backend 휴대폰 푸시(FCM) 신설에 맞춰(자세한 구조는 lof-backend CLAUDE.md "휴대폰 푸시" 참고) 이 저장소의 쪽지 발송
3곳이 `push_outbox`(lof-backend 소유)에 줄을 넣는다. **이 저장소에는 Firebase 키가 없다** — 실제 발송은 lof-backend가 한다.
- 회원 상세 '쪽지' 탭(`POST /api/members/{id}/messages`), 쪽지함 단건(`POST /api/inbox/messages`, **수신자가 member일 때만**),
  단체쪽지(`POST /api/inbox/broadcast`) → `type=gym_message`, 제목 = 지점 이름.
- 공지·이벤트 발송(`POST /api/messages/broadcast`) → `type=chat`, 제목 = "지점 이름 + 공지/이벤트"(앱 쪽지함 표기와 같게).
  실제로 저장에 성공한 수신자만 넣는다.
- `PushOutboxService`는 실패를 삼킨다(쪽지 저장이 이미 끝났으므로) — 컨트롤러에 트랜잭션이 없어서다. 단체 발송은
  500명 단위 다중 VALUES INSERT 한 번.
- 운영 순서: lof-backend `PROD_DEPLOY_20261231_push.sql`(2027-01-01 적용 완료) → lof-backend → lof-admin. 순서가 어긋나도 쪽지는 나가고 푸시만 빠진다
  (`push_outbox`를 잠시 없앤 상태로 발송해 쪽지 저장·경고 로그만 남는 것 확인).
- 검증(로컬 17593): 회원 상세 1줄, 쪽지함 단건(회원) 1줄·(관리자) 0줄, 단체쪽지(여성·만료 23명) 23줄, 트레이너 대상 공지 7줄.
  테스트 쪽지·대화방·대기열 원복, `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-56. 단체쪽지 이용상태에 '만료 예정(30일 이내)' 추가 (2026-12-31)
메인 사이트 개편안 검토 1-2("만료 예정 회원 52명에게 쪽지")에서 단체쪽지로 그 대상을 고를 방법이 없다는 게 드러나 추가했다.
- `CrmMessageMapper.broadcastTargetFilter`에 `validity='expiring'` 분기, `inbox.html` 이용상태 셀렉트에 옵션 추가.
- **기준(사용자 결정)은 '만료 및 예정 회원 관리'와 같다** — 회원의 가장 늦은 이용권 만료일(PT 제외)이 오늘~30일 이내
  (`ReRegistrationMapper`의 `me`와 같은 계산). 회원관리 상단 카드의 '만료예정'(이용권·락커·운동복 중 하나라도 30일 이내,
  `MemberMapper.summaryCounts`)과는 다르다 — 회원권이 남아 있는데 락커만 곧 끝나는 회원은 여기엔 안 들어간다
  (로컬 LF01: 카드 기준 90명 / 이 기준 54명).
- 검증(로컬 17593): 전체 640 / 유효 583 / 만료 예정 54 / 만료 57, 여성+만료 예정 18. headless Chrome에서 단체쪽지 버튼을 실제로
  눌러 옵션을 고르면 발송 대상 표시가 54명으로 바뀌는 것, 콘솔 오류 0. `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-57. 단체쪽지 '공지사항으로 발송' → 앱 헬스장 공지 칸에도 반영 (2026-12-31)
메인 사이트 개편안 검토 1-3(전체 공지 시연)에서, 공지 체크 단체쪽지가 앱 쪽지함으로만 가고 앱 헬스장 정보의
'공지사항' 칸(= 설정 화면 공지 메모, `gym_setting.notice`)과 연결되지 않는다는 게 드러났다. 사용자 결정으로 연결했다.
- `POST /api/inbox/broadcast`에서 `notice=true`면 쪽지 저장·푸시 대기열 등록 뒤 `GymSettingMapper.upsertNotice`로 그 지점
  공지 메모를 같은 내용으로 덮어쓴다. 설정을 한 번도 저장하지 않은 지점은 행이 없어서 지점 이름만 채운 행을 새로 만든다
  (id는 `upsert`와 같은 MAX+1 방식).
- **쪽지는 고른 대상에게만 가지만, 공지 칸은 지점에 하나라 지점 회원 전체에게 보인다** — 창에 안내 문구, 확인 창에도 한 줄.
- 공지 칸 갱신이 실패해도 쪽지는 이미 저장됐으므로 발송 결과는 그대로 돌려주고 `noticeUpdated=false`로 알린다(화면이 설정에서
  직접 고치라고 안내). 쪽지함 단건 발송의 공지 체크는 앱 공지 칸을 바꾸지 않는다.
- 검증(로컬 17593 + lof-backend 17594): 여성·만료 예정 18명 공지 단체쪽지 → `noticeUpdated:true`, LF01 회원 토큰으로
  `GET /api/gym/setting?gymCode=LF01`의 `notice`가 새 문구. 공지 체크 없이 보내면 공지 메모 그대로. 행 없는 지점 INSERT 경로는
  임시 지점을 만든 트랜잭션에서 두 번 실행해 1행·두 번째 값으로 갱신되는 것 확인 후 ROLLBACK. 테스트 쪽지·대기열 원복,
  공지 메모·`updated_at` 원래 값으로 복원, `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-58. 회원 앱 상담 신청 — 상담 관리 목록·처리·대기 배지 (2027-01-01)
메인 사이트 개편안 검토 1-8(사용자 결정). 회원이 앱에서 신청하면 lof-backend가 `consult`에 `result='APP_REQUEST'` 한 줄을 넣는다
(구조는 lof-backend CLAUDE.md "회원 앱 상담 신청"). 이 저장소는 보여 주고 처리하는 쪽만 맡는다. **스키마 변경 없음.**
- **사이드바 '상담 관리' 배지** = 지점의 `APP_REQUEST` 건수(`GET /api/consults/app-request-count`). 상담 관리 화면 위에는 같은 건수로 안내 줄 + '신청 건 보기'.
- 유형 필터에 **'앱 상담 신청 대기'**(`type=APP_REQUEST` → `c.result='APP_REQUEST'`). 이 필터를 고르면 월 필터를 푼다 — 지난달 신청도 처리 전이면 보여야 한다.
- 목록의 앱 신청 줄에만 **'처리'** 버튼 — 회원이 남긴 내용을 보고 결과(등록 완료/미결정/노쇼)와 담당자를 저장한다
  (`PATCH /api/consults/{id}/result`, 그 외 값 400). 저장하면 대기에서 빠지고 배지·안내 줄도 즉시 갱신. 이 화면엔 원래 상담 수정 기능이 없어 결과만 바꾸는 전용 API를 뒀다.
- 상단 신규/기존 통계(`countStats`)는 앱 신청도 '기존 회원 상담'으로 센다(처리 전 포함).
- 검증(로컬 17593 + lof-backend, headless Chrome): 배지 1 → 안내 줄 → 필터 전환(월 해제) → 처리 창(결과 미선택 시 안내) → 등록 완료 저장 →
  배지·안내 줄 사라짐·목록 0건, DB `REGISTERED`/담당자 저장, 허용 외 결과 400. 콘솔 오류 0, `./gradlew test` 통과. 테스트 데이터 삭제. 2027-01-01 운영 배포(3-1-62).

### 3-1-59. MAK 리포트 — 이번 달 매출 요약 카드 (2027-01-01)
메인 사이트 개편안 검토 1-9(사용자 결정: 리포트에 월 매출 요약 추가). 지점 전체 리포트(`/report-preview`) 플랜 카드 아래에 `#planRevenue` 카드를 넣었다. **스키마 변경 없음, 조회 전용.**
- 범위: 기준월 1일~기준일. 비교: 지난달 1일~같은 날짜(지난달이 더 짧으면 말일로 맞춤, 예: 03-31 → 02-01~02-28). 날짜는 KST 기준일(`baseDate`)로 Java에서 계산.
- `ReportPreviewMapper.findMonthlyRevenue` — `sale`에서 `amount - refund_amount`(환불 차감, `SaleMapper.revenueStats`와 같은 계산). 회원권 = MEMBERSHIP+GROUP, PT, 부가상품 = LOCKER+ITEM, 합계·결제 건수·지난달 같은 기간 합계.
- **트레이너 화면·앱(`?app=1`)에서는 뺀다** — `scopeToTrainer`가 `revenue`를 지우고, 화면도 `appMode`/트레이너 스코프면 숨긴다. 지점 매출은 트레이너에게 보일 값이 아니다.
- 엑셀 일괄등록으로 옮긴 이용권은 매출이 0원이라(3-1-32) 카드 하단에 그 사실과 '매출 관리' 링크를 적었다.
- 검증(로컬 LF01, 기준일 2026-12-23): 회원권 13,731,000 / PT 40,559,200 / 부가 1,710,500 / 합계 56,000,700원 · 133건, 지난달 11.01~11.23 48,751,200원(▲15%) — 직접 SQL과 일치. 03-31 기준 비교 범위 02-01~02-28 확인. headless Chrome에서 관리자 화면 표시, 트레이너·앱 화면 숨김, 1440·1024 가로 스크롤 없음, 콘솔 오류 0. `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-60. 대시보드 루틴 이행률 — 분모를 '루틴 대상 회원'으로 (2027-01-01)
메인 사이트 개편안 검토 1-10. 홈 문구는 "루틴을 계획한 회원의 실천율"인데 위젯(`DashboardMapper.routineComplianceStats`)은 담당 트레이너가 배정된 회원 전체를 분모로 셌다. **사용자 결정으로 계산을 문구에 맞췄다.** 스키마 변경 없음.
- **분모** = 기간 안에 **만들어지거나 다시 노출된**(`COALESCE(republished_at, created_at)`, KST 날짜) 보이는 상태(`is_visible=1`)의 추천 루틴이 대상으로 삼은 지점 회원. 대상 판정은 lof-backend `RoutineMapper.findRecommended`와 **같은 규칙**(담당 = `user_profiles.trainer_id`, 개별 지정 / 대상 미지정 = 담당 전원 / 그룹 필터 회원 유형·성별·연령대·운동 목적·특이사항)을 `<sql id="routineTargetsMember">`에 옮겼다 — **앱 규칙을 바꾸면 여기도 같이 고칠 것.**
- **분자** = 그 회원 중 기간 안에 추천 루틴으로 운동 기록(`exercise_records.recommended_routine_id`)을 남긴 회원. 분모에 없는 회원(기간 전에 만든 루틴으로 운동한 회원)은 세지 않는다.
- 기간 = KST 오늘 − N일 ~ 오늘(Java에서 계산, 운영 DB는 UTC). 응답 키 `assigned`/`completed`는 대시보드·매출·트레이너 화면이 그대로 읽어 이름을 유지했다(`assigned` = 루틴 대상 수). 대시보드 위젯 문구는 '완료 N명 / 루틴 대상 N명' + 기준 한 줄.
- 나중에 숨긴 루틴은 대상에서 빠진다(앱 노출 규칙과 같게).
- 검증(로컬 LF01): 30일 2명/1명, 7일 2명/0명 — 직접 SQL과 일치(최근 루틴은 seo의 전원 대상 루틴뿐). 임시 루틴으로 개별 지정 3명 → +3, 그룹 '여자' → 담당 여성 57명 추가, 숨김·기간 밖 생성 → 원래 값, 정리 후 원복. headless Chrome에서 대시보드 '완료 1명 / 루틴 대상 2명 · 50%', 매출·트레이너 화면 정상, 콘솔 오류 0. `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-61. MAK 리포트 — 질문이 잦은 무료 회원 명단 (2027-01-01)
메인 사이트 개편안 검토 1-11(사용자 결정: MAK 리포트에 명단 추가). 홈의 "자세를 자주 묻는 회원에게 유료 구독권을 제안하세요"를 실제로 할 수 있게 리포트에 `#sec-askers` 섹션을 넣었다. **스키마 변경 없음, 조회 전용.**
- **질문** = 회원이 트레이너 대화방에 보낸 메시지(`chat_message.sender_id = message_conversation.member_id`, `category IN ('쪽지','기록')`). 앱의 피드백 요청 쪽지가 여기에 들어가고(회원은 트레이너에게 자유 텍스트를 못 보낸다, 3-1-5), 원포인트 신청 대화방은 뺀다. 합성 데이터의 질문답변 시트도 같은 테이블이다.
- **대상** = 지점 승인 회원 중 `tier`가 비었거나 BASIC, 기준일까지 **최근 30일 질문 2회 이상**(사용자 결정 — 무료 질문 월 2회와 같은 선). 집계 구간(일간·주간·월간)과 무관하게 30일 고정(`ASK_WINDOW_DAYS`/`ASK_MIN_QUESTIONS`). 날짜는 KST(`CONVERT_TZ`).
- 칸: 회원 · 연락처 · 담당 트레이너 · 질문 수 · **주당 운동**(같은 기간 운동 기록이 있는 날 × 7 / 30) · 마지막 질문. **추천 구독권은 표시하지 않는다**(사용자 결정 — 트레이너가 판단).
- 트레이너 화면·앱은 자기 담당만(서버 `scopeToTrainer`/화면 `scopeToTrainer` 둘 다 `frequentAskers` 필터). 앱에서는 담당 트레이너·마지막 질문 칸을 빼 4칸.
- 검증(로컬 LF01, 기준일 2026-12-23): 148명(2회 118 / 3회 30) — 직접 SQL과 일치, 운동 일수 표본 대조 일치. headless Chrome에서 관리자 148명·6칸, 트레이너(zz99_t01) 22명, 앱 390·360px 4칸·표 336/360·306/330·페이지 가로 스크롤 없음, 콘솔 오류 0. `./gradlew test` 통과. 2027-01-01 운영 배포(3-1-62).

### 3-1-62. 운영 배포 — 푸시 대기열·단체쪽지 2건·상담 신청·리포트 매출/질문 명단·루틴 이행률 (2027-01-01 02:03)
3-1-55 ~ 3-1-61(`155ee3a` ~ `c07a193`, 6개 커밋)을 운영에 반영했다. lof-backend·linkonfit과 한 번에 배포했고 순서는
**SQL(lof-backend `PROD_DEPLOY_20261231_push.sql` + 구독 지급량) → lof-backend → lof-admin → linkonfit**이다 — 이 저장소의 쪽지 발송이
`push_outbox`에 쓰므로 테이블이 먼저 있어야 한다(없어도 쪽지는 나가지만 푸시 줄이 빠진다). 이 저장소 자체의 SQL은 없다.
- 기존 jar를 `lof-admin.jar.bak_20270101_020339`로 백업 후 교체. 로컬 빌드·업로드·라이브 jar sha256 일치(`047b85d4…`),
  `Started LinkFitAdminApplication in 7.721 seconds`, 재시작 직후·약 1분 뒤 ERROR 0건. jar 안 `report-preview.html`에 `sec-askers`·`planRevenue` 포함 확인.
- 검증: 서버 안 `/login` 200, `/consults`·`/api/consults/app-request-count`·`/report-preview`·`/api/dashboard/routine-compliance` 비로그인 302,
  공인 도메인 `/login` 200. 네 서비스 모두 active.
  **운영 관리자 세션으로 화면을 열지 않았다**(실데이터 노출 회피, 3-1-34 원칙) — 화면 동작은 로컬에서 검증(3-1-55 ~ 3-1-61).
- 운영 푸시는 아직 꺼져 있다(lof-backend에 Firebase 키 없음) — 쪽지는 정상 발송되고 대기열 줄만 1시간 뒤 만료된다.
- 되돌리기: 백업 jar를 제자리에 복사하고 재시작(이 저장소 기준 DB 변경 없음).
