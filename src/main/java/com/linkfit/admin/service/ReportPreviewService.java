package com.linkfit.admin.service;

import com.linkfit.admin.domain.ReportTodoTemplate;
import com.linkfit.admin.mapper.ReportPreviewMapper;
import com.linkfit.admin.mapper.ReportTodoCheckMapper;
import com.linkfit.admin.mapper.ReportTodoTemplateMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 분석 리포팅·TODO 시스템 <b>미리보기</b> 조립 — 읽기 전용.
 *
 * <p>개발 지시서의 리포트/TODO가 실제 데이터로 어떤 모습이 되는지 확인하기 위한 화면이 쓴다.
 * 원천 테이블에 쓰기 없음, {@code report_*} 테이블 없음, 이벤트 훅·스케줄러·푸시 없음.
 *
 * <p><b>개인정보</b>: 지시서 규칙 2는 리포트 본문에 이름·전화번호를 출력하지 않도록 했으나,
 * <b>2026-12-25 사용자 지시로 이 화면에 한해 뒤집었다</b> — 실제 세일즈 연락에 쓰려면 누구인지와
 * 연락처가 보여야 한다. 이름은 마스킹하지 않고 그대로 내리고, 식별은 계정 id 대신
 * {@code user_profiles.contact}(연락처)로 한다. 이메일·대화 원문·트레이너 메모는 여전히
 * 조회하지 않는다(매퍼 SELECT 목록에 해당 컬럼이 없다).
 */
@Service
public class ReportPreviewService {

    /** 스키마 접두어 허용 형식 — 식별자 + 마침표 하나, 또는 빈 문자열. */
    private static final Pattern SCHEMA_PATTERN = Pattern.compile("^(?:[A-Za-z0-9_]+\\.)?$");

    private final ReportPreviewMapper mapper;

    /**
     * 지점이 직접 정한 매일 반복 TODO 항목. 리포트가 보는 덤프 사본({@code report.preview.schema})이
     * 아니라 <b>현재 접속 DB</b>에서 읽는다 — 이 설정은 관리자가 지금 입력하는 값이라,
     * 조회 대상 스키마가 무엇이든 언제나 지금 쓰고 있는 DB에 있어야 한다.
     */
    private final ReportTodoTemplateMapper todoTemplateMapper;
    private final ReportTodoCheckMapper todoCheckMapper;
    /** 대면 및 TM 기록 — 위 두 설정과 같은 이유로 현재 접속 DB에서 읽는다. */
    private final ReportContactLogService contactService;

    /**
     * 조회 대상 스키마 접두어. 비워두면 현재 접속 DB(=운영/로컬 실 데이터)를 그대로 읽는다.
     * 미리보기 단계에서만 운영 덤프 사본을 가리키고, 실 전환 시 이 값을 비운다.
     */
    @Value("${report.preview.schema:}")
    private String schema;

    public ReportPreviewService(ReportPreviewMapper mapper,
                                ReportTodoTemplateMapper todoTemplateMapper,
                                ReportTodoCheckMapper todoCheckMapper,
                                ReportContactLogService contactService) {
        this.mapper = mapper;
        this.todoTemplateMapper = todoTemplateMapper;
        this.todoCheckMapper = todoCheckMapper;
        this.contactService = contactService;
    }

    @PostConstruct
    void validateSchema() {
        if (schema == null) {
            schema = "";
        }
        if (!SCHEMA_PATTERN.matcher(schema).matches()) {
            throw new IllegalStateException(
                    "report.preview.schema 형식이 올바르지 않습니다(식별자+마침표만 허용): " + schema);
        }
    }

    /**
     * 리포트 선택 메뉴용 트레이너 목록. 동명이인을 가릴 수 있도록 연락처
     * ({@code trainerPhone})를 함께 내려준다 — 계정 id는 응답에 남아 있지만(스코프 전환에
     * 쓰인다) 화면에는 연락처를 보여준다.
     */
    public List<Map<String, Object>> trainerOptions(Long gymId) {
        return mapper.findTrainerList(schema, gymId);
    }

    private static final java.time.ZoneId KST = java.time.ZoneId.of("Asia/Seoul");

    /** 리포트의 "오늘" — 서버 시간대가 아니라 한국 날짜. */
    public static LocalDate todayKst() {
        return LocalDate.now(KST);
    }

    /** 미리보기 전체 데이터. rangeType: daily | weekly | monthly */
    public Map<String, Object> build(Long gymId, LocalDate baseDate, String rangeType) {
        return build(gymId, baseDate, rangeType, null);
    }

    /**
     * 미리보기 전체 데이터.
     *
     * @param scopeTrainerId 이 값이 있으면 그 트레이너의 담당분만 남겨서 돌려준다. 앱(WebView)
     *        리포트처럼 <b>지점 전체를 봐선 안 되는 세션</b>용 — 화면단 필터링과 달리 응답
     *        자체에 다른 트레이너의 행이 실리지 않는다. 관리자 화면은 이 값 없이 호출하고
     *        기존대로 화면단에서 추린다(같은 규칙을 양쪽에 두되 경계는 서버가 쥔다).
     */
    public Map<String, Object> build(Long gymId, LocalDate baseDate, String rangeType,
                                      String scopeTrainerId) {
        return build(gymId, baseDate, rangeType, scopeTrainerId, false);
    }

    /**
     * @param appView 앱 '내 리포트' 화면이면 true — 월간을 선택일부터 30일로 잡는다(2026-12-29 결정,
     *        기획 회신 07). 관리자 리포트는 그달 1일~말일(결정 D1) 그대로다.
     */
    public Map<String, Object> build(Long gymId, LocalDate baseDate, String rangeType,
                                      String scopeTrainerId, boolean appView) {
        if (rangeType == null || !java.util.Set.of("daily", "weekly", "monthly").contains(rangeType)) {
            rangeType = "daily";
        }
        Ranges rg = Ranges.of(baseDate, rangeType, appView);
        LocalDate rangeStart = rg.rangeStart();
        LocalDate rangeEnd   = rg.rangeEnd();

        Map<String, Object> summary   = nz(mapper.findGymSummary(schema, gymId, baseDate, rangeStart, rangeEnd));
        Map<String, Object> drift     = nz(mapper.findAssignmentDrift(schema, gymId));
        Map<String, Object> freshness = nz(mapper.findDataFreshness(schema));

        List<Map<String, Object>> trainers   = mapper.findTrainerSummary(schema, gymId, baseDate, rangeStart, rangeEnd);
        List<Map<String, Object>> expiring   = mapper.findExpiringMembers(schema, gymId, baseDate, rangeStart, rangeEnd);
        // 지난 만료·월초 명부 구간은 Ranges에 설명이 있다. 상담 후보·건수·TODO에는 섞지 않는다.
        List<Map<String, Object>> expiredPast = rg.pastEnd() == null
                ? List.of()
                : mapper.findExpiringMembers(schema, gymId, baseDate, rg.pastStart(), rg.pastEnd());
        List<Map<String, Object>> rosterNext = rg.rosterStart() == null
                ? List.of()
                : mapper.findExpiringMembers(schema, gymId, baseDate, rg.rosterStart(), rg.rosterEnd());
        List<Map<String, Object>> ptRows     = mapper.findPtDepletion(schema, gymId, baseDate);
        List<Map<String, Object>> lessons    = mapper.findScheduledLessons(schema, gymId, baseDate);
        List<Map<String, Object>> unassigned = mapper.findUnassignedMembers(schema, gymId);
        List<Map<String, Object>> holds      = mapper.findHoldMembers(schema, gymId, baseDate);
        // 질문이 잦은 무료 회원 — 집계 구간과 무관하게 기준일까지 최근 30일(1-11 결정).
        List<Map<String, Object>> frequentAskers = mapper.findFrequentAskers(schema, gymId,
                baseDate.minusDays(ASK_WINDOW_DAYS - 1), baseDate, ASK_MIN_QUESTIONS);
        for (Map<String, Object> a : frequentAskers) {
            double perWeek = toLong(a.get("workoutDays")) * 7.0 / ASK_WINDOW_DAYS;
            a.put("workoutsPerWeek", Math.round(perWeek * 10) / 10.0);
        }

        List<Map<String, Object>> ptEstimates = estimatePtDepletion(ptRows, rangeType);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("schema", schema.isEmpty() ? "(현재 접속 DB)" : schema.replace(".", ""));
        // 화면 경고 문구를 가르는 값 — 덤프 사본을 읽을 때만 "최신이 아니다 / 시간대가 9시간
        // 어긋난다"가 참이다. 문자열(schema)을 화면에서 비교하면 라벨만 바뀌어도 깨지므로
        // 판정 자체를 서버가 내려준다.
        out.put("liveSchema", schema.isEmpty());
        out.put("gymId", gymId);
        out.put("gymName", mapper.findGymName(schema, gymId));
        out.put("baseDate", baseDate.toString());
        out.put("rangeType", rangeType);
        out.put("appView", appView);
        out.put("rangeStart", rangeStart.toString());
        out.put("rangeEnd", rangeEnd.toString());
        out.put("freshness", freshness);
        out.put("summary", summary);
        out.put("drift", drift);
        out.put("trainers", trainers);
        out.put("expiring", expiring);
        out.put("expiredPast", expiredPast);
        out.put("pastStart", baseDate.withDayOfMonth(1).toString());
        out.put("pastEnd", baseDate.minusDays(1).toString());
        out.put("rosterNext", rosterNext);
        if (rg.rosterStart() != null) {
            out.put("rosterStart", rg.rosterStart().toString());
            out.put("rosterEnd", rg.rosterEnd().toString());
        }
        out.put("ptEstimates", ptEstimates);
        out.put("lessons", lessons);
        out.put("unassigned", unassigned);
        out.put("holds", holds);
        out.put("frequentAskers", frequentAskers);
        out.put("askWindowDays", ASK_WINDOW_DAYS);
        out.put("askMinQuestions", ASK_MIN_QUESTIONS);
        List<Map<String, Object>> todos = buildTodoPreview(
                trainers, ptEstimates, unassigned, todoTemplateMapper.findEnabledByGym(gymId));
        applyTodoChecks(todos, gymId, baseDate);
        out.put("todos", todos);
        out.put("unavailable", unavailableSections());
        out.put("revenue", monthlyRevenue(gymId, baseDate));
        // 회원별 최근 상담 기록 — 후보 명단에 '최근 거절'·'재연락' 표시를 얹는다(결정 D5: 거절해도
        // 후보에서 빼지 않고 표시만). 앱 세션은 자기 담당 회원 것만 받는다.
        out.put("contactLatest", contactService.latestPerMember(gymId,
                scopeTrainerId == null || scopeTrainerId.isBlank() ? null : scopeTrainerId));

        if (scopeTrainerId != null && !scopeTrainerId.isBlank()) {
            scopeToTrainer(out, scopeTrainerId);
        }
        return out;
    }

    /**
     * 이번 달 1일~기준일 매출과 지난달 같은 기간(지난달 1일~같은 날짜, 그달 말일을 넘지 않게) 합계.
     * 기간 선택(일간·주간·월간)과 무관하게 항상 기준일이 속한 달이다.
     */
    Map<String, Object> monthlyRevenue(Long gymId, LocalDate baseDate) {
        LocalDate monthStart = baseDate.withDayOfMonth(1);
        LocalDate prevStart = monthStart.minusMonths(1);
        LocalDate prevEnd = prevStart.withDayOfMonth(
                Math.min(baseDate.getDayOfMonth(), prevStart.lengthOfMonth()));
        Map<String, Object> rev = new LinkedHashMap<>(
                nz(mapper.findMonthlyRevenue(schema, gymId, monthStart, baseDate, prevStart, prevEnd)));
        rev.put("monthStart", monthStart.toString());
        rev.put("monthEnd", baseDate.toString());
        rev.put("prevStart", prevStart.toString());
        rev.put("prevEnd", prevEnd.toString());
        return rev;
    }

    /**
     * 응답에서 한 트레이너의 담당분만 남긴다(report-preview.html의 scopeToTrainer와 같은 규칙).
     * 담당 미배정은 지점 공통 항목이고 홀딩 목록엔 담당 트레이너 정보가 없어 가를 수 없으므로
     * 둘 다 비운다. 요약 카드는 지점 집계 대신 그 트레이너 행의 값으로 다시 만든다.
     */
    @SuppressWarnings("unchecked")
    private void scopeToTrainer(Map<String, Object> out, String trainerId) {
        List<Map<String, Object>> trainers = (List<Map<String, Object>>) out.get("trainers");
        Map<String, Object> me = trainers.stream()
                .filter(r -> trainerId.equals(asString(r.get("trainerId"))))
                .findFirst().orElse(null);

        out.put("trainerRow", me);
        out.put("scopeTrainerId", trainerId);
        out.put("trainers", me != null ? List.of(me) : List.of());
        retainTrainer(out, "expiring", trainerId);
        retainTrainer(out, "expiredPast", trainerId);
        retainTrainer(out, "rosterNext", trainerId);
        retainTrainer(out, "ptEstimates", trainerId);
        retainTrainer(out, "lessons", trainerId);
        retainTrainer(out, "todos", trainerId);
        retainTrainer(out, "frequentAskers", trainerId);
        out.put("unassigned", List.of());
        out.put("holds", List.of());
        // 지점 매출은 지점 관리자용 — 트레이너 리포트(앱 포함)에는 싣지 않는다.
        out.remove("revenue");

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("approvedMembers", me == null ? 0L : toLong(me.get("assignedByTm")));
        summary.put("expiringMembers", me == null ? 0L : toLong(me.get("expiringMembers")));
        summary.put("ptHolders",       me == null ? 0L : toLong(me.get("ptHolders")));
        summary.put("scheduledToday",  me == null ? 0L : toLong(me.get("scheduledToday")));
        summary.put("onHold", null);
        out.put("summary", summary);
    }

    /**
     * 저장된 완료 체크를 TODO 목록에 얹는다. 체크는 <b>기준일마다 따로</b> 쌓이므로,
     * 날짜를 바꾸면 그 날짜의 체크가 보인다.
     */
    @SuppressWarnings("unchecked")
    private void applyTodoChecks(List<Map<String, Object>> todos, Long gymId, LocalDate baseDate) {
        List<Map<String, Object>> rows = todoCheckMapper.findByGymAndDate(gymId, baseDate);
        if (rows.isEmpty()) return;

        java.util.Set<String> doneKeys = new java.util.HashSet<>();
        for (Map<String, Object> r : rows) {
            // tinyint(1)은 MyBatis가 Boolean으로 내려주지만, 드라이버/컬럼 타입에 따라
            // 숫자로 올 수도 있어 둘 다 받는다.
            Object done = r.get("done");
            boolean isDone = Boolean.TRUE.equals(done) || toLong(done) == 1L;
            if (isDone) {
                doneKeys.add(asString(r.get("trainerId")) + "\u0000" + asString(r.get("itemKey")));
            }
        }
        for (Map<String, Object> card : todos) {
            String owner = todoCheckOwner(asString(card.get("trainerId")));
            for (Map<String, Object> item : (List<Map<String, Object>>) card.get("items")) {
                Object key = item.get("itemKey");
                if (key != null && doneKeys.contains(owner + "\u0000" + key)) {
                    item.put("done", true);
                }
            }
        }
    }

    /**
     * 체크를 누구 몫으로 저장할지. 트레이너가 없는 지점 공통 카드(담당 미배정 등)는
     * {@code trainerId}가 null이라 그대로는 NOT NULL 컬럼에 넣을 수 없어 고정 키를 쓴다.
     */
    public static String todoCheckOwner(String trainerId) {
        return (trainerId == null || trainerId.isBlank()) ? GYM_SCOPE_OWNER : trainerId;
    }

    /** 질문이 잦은 무료 회원 — 최근 30일, 2회 이상(2027-01-01 사용자 결정, 무료 질문 월 2회와 같은 선). */
    static final int ASK_WINDOW_DAYS = 30;
    static final int ASK_MIN_QUESTIONS = 2;

    /** 지점 공통 TODO의 소유자 키 — 실제 user_id와 겹치지 않도록 밑줄 두 개로 감쌌다. */
    public static final String GYM_SCOPE_OWNER = "__GYM__";

    @SuppressWarnings("unchecked")
    private void retainTrainer(Map<String, Object> out, String key, String trainerId) {
        List<Map<String, Object>> rows = (List<Map<String, Object>>) out.get(key);
        if (rows == null) return;
        out.put(key, rows.stream()
                .filter(r -> trainerId.equals(asString(r.get("trainerId"))))
                .toList());
    }

    /**
     * PT 소진 예상 — 지시서 2.1.1 기준. 월간은 최근 3개월, 주간은 최근 4주 평균 사용량으로
     * 잔여 횟수를 나눈다. 평균이 0이면(사용 이력 없음) 소진 시점을 추정할 수 없다.
     */
    private List<Map<String, Object>> estimatePtDepletion(List<Map<String, Object>> rows, String rangeType) {
        boolean weekly = "weekly".equals(rangeType) || "daily".equals(rangeType);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            long remaining = toLong(r.get("remaining"));
            long used      = toLong(weekly ? r.get("used4w") : r.get("used3m"));
            double periods = weekly ? 4.0 : 3.0;
            double avg     = used / periods;

            Map<String, Object> e = new LinkedHashMap<>();
            e.put("memberId",    r.get("memberId"));
            e.put("memberName",  r.get("memberName"));
            e.put("memberPhone", r.get("memberPhone"));
            e.put("trainerId",   r.get("trainerId"));
            e.put("trainerName", r.get("trainerName"));
            e.put("trainerPhone", r.get("trainerPhone"));
            e.put("remaining",   remaining);
            e.put("usedInWindow", used);
            e.put("unit",        weekly ? "주" : "개월");
            e.put("avgPerPeriod", Math.round(avg * 10) / 10.0);
            if (avg > 0) {
                double left = remaining / avg;
                e.put("periodsLeft", Math.round(left * 10) / 10.0);
                e.put("depletingSoon", left <= 1.0);
                e.put("estimatable", true);
            } else {
                e.put("periodsLeft", null);
                e.put("depletingSoon", false);
                e.put("estimatable", false);
            }
            out.add(e);
        }
        out.sort(PT_URGENCY);
        return out;
    }

    /**
     * PT 목록은 급한 회원부터 — 예상 소진이 빠른 순(소진 임박이 자연히 맨 위), 같으면 잔여가
     * 적은 순. 사용 이력이 없어 추정 불가인 회원은 뒤로 모은다.
     * 예전엔 쿼리의 잔여 많은 순 그대로라 첫 임박 회원이 167번째에 나왔다(MAK 검수 p7).
     */
    static final Comparator<Map<String, Object>> PT_URGENCY = Comparator
            .comparing((Map<String, Object> e) -> !Boolean.TRUE.equals(e.get("estimatable")))
            .thenComparing(e -> e.get("periodsLeft") == null ? Double.MAX_VALUE
                                                              : ((Number) e.get("periodsLeft")).doubleValue())
            .thenComparingLong(e -> toLong(e.get("remaining")))
            .thenComparing(e -> String.valueOf(e.get("memberId")));

    /**
     * 출근체크 시 생성될 TODO 미리보기 — <b>실제로 만들지 않고</b> 어떤 항목이 뜰지만 계산한다.
     * 일반 TODO 유형은 지시서 {@code [결정 필요] #2}로 아직 미정이라 여기에 포함하지 않는다.
     */
    private List<Map<String, Object>> buildTodoPreview(List<Map<String, Object>> trainers,
                                                       List<Map<String, Object>> ptEstimates,
                                                       List<Map<String, Object>> unassigned,
                                                       List<ReportTodoTemplate> dailyItems) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> t : trainers) {
            String trainerId = asString(t.get("trainerId"));
            List<Map<String, Object>> items = new ArrayList<>();

            // 지점이 정한 매일 반복 항목 — 날짜와 무관하게 항상 맨 위에 들어간다.
            for (ReportTodoTemplate d : dailyItems) {
                items.add(todo("tpl:" + d.getId(), d.getTitle(),
                               "매일 반복 항목", "매일"));
            }

            long lessons = toLong(t.get("scheduledToday"));
            if (lessons > 0) {
                items.add(todo("auto:lessons", "대면 수업 진행",
                               lessons + "건 (PT·원포인트)", "가능"));
            }
            long expiring = toLong(t.get("expiringMembers"));
            if (expiring > 0) {
                items.add(todo("auto:expiring", "회원권 만료 대상 연락",
                               expiring + "명", "가능"));
            }
            long soon = ptEstimates.stream()
                    .filter(p -> trainerId.equals(asString(p.get("trainerId"))))
                    .filter(p -> Boolean.TRUE.equals(p.get("depletingSoon")))
                    .count();
            if (soon > 0) {
                items.add(todo("auto:pt-soon", "PT 소진 임박 대상 연락",
                               soon + "명", "가능"));
            }
            items.add(todo(null, "OT 상시 대상 확인", "리포트 미연동", "불가"));

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("trainerId", trainerId);
            row.put("trainerName", t.get("trainerName"));
            row.put("items", items);
            out.add(row);
        }
        // 트레이너가 한 명도 없는 지점이면 매일 항목이 어디에도 안 붙으므로 지점 몫으로 보여준다.
        if (trainers.isEmpty() && !dailyItems.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (ReportTodoTemplate d : dailyItems) {
                items.add(todo("tpl:" + d.getId(), d.getTitle(),
                               "매일 반복 항목", "매일"));
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("trainerId", null);
            row.put("trainerName", "(지점 공통 — 트레이너 없음)");
            row.put("items", items);
            out.add(row);
        }
        if (!unassigned.isEmpty()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("trainerId", null);
            row.put("trainerName", "(담당 미배정 — 지점 공통)");
            row.put("items", List.of(
                    todo("auto:unassigned", "담당 트레이너 배정",
                         unassigned.size() + "명 대기", "가능(자동배정은 미구현)")));
            out.add(row);
        }
        return out;
    }

    /**
     * TODO 한 줄.
     *
     * @param itemKey 날짜가 바뀌어도 같은 항목으로 알아보는 키 — 완료 체크
     *        ({@code report_todo_checks})가 이 값으로 붙는다. 제목을 키로 쓰면 항목 이름만
     *        바꿔도 체크가 끊어지므로 쓰지 않는다. {@code "불가"} 항목은 체크 대상이 아니라
     *        키가 없어도 된다.
     */
    private Map<String, Object> todo(String itemKey, String title, String detail, String status) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("itemKey", itemKey);
        m.put("title", title);
        m.put("detail", detail);
        m.put("status", status);
        // 체크 가능 여부는 서버가 정한다 — "불가"는 아직 데이터 자체가 없는 항목이다.
        m.put("checkable", itemKey != null && !"불가".equals(status));
        m.put("done", false);
        return m;
    }

    /**
     * 필요한 기록이 아직 없어 계산할 수 없는 항목 — 화면에 빈 칸이 아니라 사유로 표시한다.
     * 관리자가 읽는 문구라 테이블·API 이름을 쓰지 않는다(12-28 재검수 CRM 06). 기술적 근거는 아래 주석:
     * OT — trainer_schedules.type이 PT/ONE_POINT뿐, OT 수업은 class_session에 있으나 리포트가 읽지 않음, 기준 [결정 필요].
     * 취소·노쇼 — trainer_schedules에 상태 컬럼 없음. 수업종료 O/X — 종료 API가 스케줄 id를 받지 않음.
     * 퇴근 누락 — staff_attendance에 수정 시각 없음. 푸시 — FCM 인프라 없음(인앱 알림함만). 자동 배정 — 배치 없음.
     */
    private List<Map<String, Object>> unavailableSections() {
        return List.of(
                blocked("OT 상시 대상", "트레이너 일정에 OT를 따로 기록하지 않고, 'OT 상시 대상'을 가를 기준도 아직 정해지지 않았습니다."),
                blocked("수업 취소·노쇼 대상제외", "수업 일정에 완료·취소·노쇼 상태를 남기지 않아 구분할 수 없습니다."),
                blocked("수업 종료 여부(O/X)", "수업을 마칠 때 어느 일정의 수업인지가 함께 기록되지 않습니다."),
                blocked("퇴근 누락 보정", "퇴근 기록이 언제 입력됐는지 남지 않아 누락 여부를 시간으로 가를 수 없습니다."),
                blocked("푸시 발송", "앱 푸시 알림이 아직 없습니다. 지금 알림은 앱 안 알림함으로만 갑니다."),
                blocked("담당 트레이너 자동 배정", "가입 1주일 후 자동으로 담당을 배정하는 기능이 아직 없습니다."));
    }

    private Map<String, Object> blocked(String title, String reason) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("reason", reason);
        return m;
    }

    // --- helpers ---

    private String asString(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    /**
     * 리포트가 조회하는 날짜 구간(2026-12-27 결정 1·2).
     *
     * <ul>
     *   <li>집계 구간 — 일간 = 선택일, 주간 = 선택일이 든 일요일~토요일, 월간 = 선택일이 든 달
     *       1일~말일. 주간·월간은 선택일보다 앞에서 시작할 수 있어 화면이 선택일 기준 남은/지난을 가른다.</li>
     *   <li>지난 만료(past) — 선택일이 든 달 1일부터, 집계 구간 시작과 선택일 중 이른 날의 전날까지.
     *       구간 안의 지난 만료는 집계 구간 쪽에 이미 들어 있으므로 그 앞쪽만 따로 조회한다.
     *       월간은 구간이 1일부터라 비어 있다({@code pastEnd == null}).</li>
     *   <li>월초 명부(roster, 월간만) — 다음 달 1일~15일. 월초에 뽑는 회원권 명부와 대조용이다.</li>
     *   <li>앱 월간(appView) — 선택일부터 30일(선택일 포함). 선택일 앞쪽이 없으므로 '남은' 일수는
     *       선택일부터 세고, 지난 만료는 위 past 구간(이달 1일~전날)으로만 따로 나간다. 월초 명부는
     *       달력 기준(선택일이 든 달의 다음 달 1~15일)으로 따로 둔다 — 30일 구간과 겹쳐도 다른 줄이다.</li>
     * </ul>
     */
    record Ranges(LocalDate rangeStart, LocalDate rangeEnd,
                  LocalDate pastStart, LocalDate pastEnd,
                  LocalDate rosterStart, LocalDate rosterEnd) {
        static Ranges of(LocalDate base, String type) {
            return of(base, type, false);
        }

        static Ranges of(LocalDate base, String type, boolean appView) {
            LocalDate start, end;
            boolean appMonthly = appView && "monthly".equals(type);
            switch (type) {
                case "weekly" -> { start = weekStartSunday(base); end = start.plusDays(6); }
                case "monthly" -> {
                    if (appMonthly) { start = base; end = base.plusDays(29); }
                    else { start = base.withDayOfMonth(1); end = base.withDayOfMonth(base.lengthOfMonth()); }
                }
                default -> { start = base; end = base; }
            }
            LocalDate pastStart = base.withDayOfMonth(1);
            LocalDate pastEnd = (start.isBefore(base) ? start : base).minusDays(1);
            if (pastEnd.isBefore(pastStart)) { pastStart = null; pastEnd = null; }
            LocalDate rosterStart = null, rosterEnd = null;
            if ("monthly".equals(type)) {
                rosterStart = base.withDayOfMonth(1).plusMonths(1);
                rosterEnd = rosterStart.withDayOfMonth(15);
            }
            return new Ranges(start, end, pastStart, pastEnd, rosterStart, rosterEnd);
        }
    }

    /** 선택일이 든 주의 일요일(결정 2: 주간 = 일요일~토요일). DayOfWeek는 월=1 … 일=7. */
    static LocalDate weekStartSunday(LocalDate d) {
        return d.minusDays(d.getDayOfWeek().getValue() % 7);
    }

    private static long toLong(Object o) {
        return o instanceof Number n ? n.longValue() : 0L;
    }

    /** MyBatis는 집계 결과가 전부 NULL인 행을 Map이 아니라 null로 매핑한다(기존 C24 NPE 전례). */
    private Map<String, Object> nz(Map<String, Object> m) {
        return m == null ? new LinkedHashMap<>() : m;
    }
}
