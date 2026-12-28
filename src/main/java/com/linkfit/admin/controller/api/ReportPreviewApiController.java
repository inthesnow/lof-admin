package com.linkfit.admin.controller.api;

import com.linkfit.admin.common.ApiResponse;
import com.linkfit.admin.security.CrmUserDetails;
import com.linkfit.admin.service.ReportContactLogService;
import com.linkfit.admin.service.ReportPreviewService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.linkfit.admin.mapper.ReportTodoCheckMapper;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 분석 리포팅·TODO 시스템 미리보기 — <b>조회 전용</b>.
 *
 * <p>지점 스코핑은 항상 {@code principal.getGymId()}만 쓴다. 클라이언트가 다른 지점 id를
 * 넘길 수 있는 파라미터 자체를 두지 않는다(이 저장소에서 반복됐던 지점 간 데이터 혼입
 * 사고를 미리보기 화면에서 다시 만들지 않기 위함).
 */
@RestController
@RequestMapping("/api/report-preview")
public class ReportPreviewApiController {

    /** 저장을 허용하는 계산형 항목 키 — 화면이 보내는 값을 그대로 믿지 않는다. */
    private static final Set<String> AUTO_KEYS =
            Set.of("auto:lessons", "auto:expiring", "auto:pt-soon", "auto:unassigned");

    private final ReportPreviewService service;
    private final ReportTodoCheckMapper todoCheckMapper;
    private final ReportContactLogService contactService;

    public ReportPreviewApiController(ReportPreviewService service,
                                      ReportTodoCheckMapper todoCheckMapper,
                                      ReportContactLogService contactService) {
        this.service = service;
        this.todoCheckMapper = todoCheckMapper;
        this.contactService = contactService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> preview(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baseDate,
            @RequestParam(required = false, defaultValue = "daily") String range,
            @RequestParam(required = false) String app) {

        // 서버 JVM 시간대와 무관하게 한국 날짜로 "오늘"을 잡는다 — UTC 서버면 오전 0~9시에
        // 전날 리포트가 열렸다(2026-12-27 기획 회신 07).
        LocalDate base = baseDate != null ? baseDate : ReportPreviewService.todayKst();
        // 트레이너 스코프는 요청 파라미터가 아니라 토큰에서만 온다 — 앱 세션이 trainerId를
        // 바꿔 다른 트레이너의 담당 회원을 들여다볼 수 있으면 안 된다. 관리자 세션은
        // null이라 기존처럼 지점 전체를 받고 화면단에서 추린다.
        // 앱 화면 기간(월간 = 선택일부터 30일): 앱 세션은 항상, 관리자는 '트레이너 앱에서 보기'(?app=1)일 때만.
        boolean appView = principal.isReportScope() || "1".equals(app);
        return ApiResponse.ok(service.build(principal.getGymId(), base, range,
                                            principal.getReportTrainerId(), appView));
    }

    /**
     * 리포트 선택 메뉴(플로팅 버튼 → 트레이너별 리포트 보기)가 쓰는 트레이너 목록.
     * 리포트 본문과 같은 스키마·같은 지점 스코핑을 따르고, 이름과 연락처도 본문과 같이
     * 그대로 내린다(2026-12-25 마스킹 해제).
     */
    /**
     * TODO 완료 체크 — {@code report_todo_checks}에만 쓴다(원천 데이터는 건드리지 않는다).
     *
     * <p>앱(리포트 전용 세션)에서 들어오면 <b>누구 몫인지는 토큰에서만</b> 읽는다. 본문의
     * {@code trainerId}는 무시한다 — 그러지 않으면 트레이너가 남의 TODO를 체크할 수 있다.
     * 관리자 세션(지점 전체 리포트·앱 미리보기)은 본문 값을 쓴다.
     */
    @PostMapping("/todos/check")
    public ApiResponse<Map<String, Object>> checkTodo(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestBody Map<String, Object> body) {

        String itemKey = body.get("itemKey") == null ? null : body.get("itemKey").toString().trim();
        if (itemKey == null || !isAllowedKey(itemKey)) {
            return ApiResponse.error("알 수 없는 TODO 항목입니다.");
        }

        LocalDate todoDate;
        try {
            Object raw = body.get("baseDate");
            todoDate = raw == null ? ReportPreviewService.todayKst() : LocalDate.parse(raw.toString());
        } catch (Exception e) {
            return ApiResponse.error("기준일 형식이 올바르지 않습니다.");
        }

        String owner = principal.isReportScope()
                ? principal.getReportTrainerId()
                : ReportPreviewService.todoCheckOwner(
                        body.get("trainerId") == null ? null : body.get("trainerId").toString());

        boolean done = Boolean.TRUE.equals(body.get("done"));
        todoCheckMapper.upsert(principal.getGymId(), owner, todoDate, itemKey, done);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("itemKey", itemKey);
        out.put("done", done);
        return ApiResponse.ok(out);
    }

    /** {@code tpl:<숫자>} 또는 미리 정해둔 계산형 키만 받는다. */
    private boolean isAllowedKey(String key) {
        if (AUTO_KEYS.contains(key)) return true;
        if (!key.startsWith("tpl:") || key.length() > 100) return false;
        String id = key.substring(4);
        return !id.isEmpty() && id.chars().allMatch(Character::isDigit);
    }

    /**
     * 대면 및 TM 기록 저장(MAK 검수 p19). TODO 체크와 같은 규칙 — 앱 세션은 <b>토큰의 트레이너</b>로만
     * 저장하고 본문의 {@code trainerId}는 무시한다. 관리자 세션(앱 화면 미리보기)은 본문 값을 쓴다.
     * 어느 쪽이든 그 트레이너의 담당 회원이 아니면 거절한다.
     */
    @PostMapping("/contacts")
    public ApiResponse<Map<String, Object>> createContact(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestBody Map<String, Object> body) {
        String trainerId = principal.isReportScope()
                ? principal.getReportTrainerId()
                : (body.get("trainerId") == null ? null : body.get("trainerId").toString().trim());
        try {
            return ApiResponse.ok(contactService.create(principal.getGymId(), trainerId,
                                                        principal.getId(), body));
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    /** 한 회원의 상담 이력. 앱 세션은 자기 담당 회원만 받는다. */
    @GetMapping("/contacts")
    public ApiResponse<List<Map<String, Object>>> contactHistory(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestParam String memberId) {
        return ApiResponse.ok(contactService.history(principal.getGymId(), memberId,
                                                     principal.getReportTrainerId()));
    }

    /**
     * 관리자 업무 보고(MAK 검수 p20) — 열람 전용. 앱 세션은 {@code ReportScopeInterceptor}가 막는다.
     * {@code mode=follow}면 재연락 명단(회원당 한 줄), {@code sort=next|recent}.
     */
    @GetMapping("/contacts/report")
    public ApiResponse<List<Map<String, Object>>> contactReport(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "all") String mode,
            @RequestParam(required = false, defaultValue = "recent") String sort) {
        return ApiResponse.ok(contactService.report(principal.getGymId(), keyword,
                                                    "follow".equals(mode), sort));
    }

    @GetMapping("/trainers")
    public ApiResponse<List<Map<String, Object>>> trainers(
            @AuthenticationPrincipal CrmUserDetails principal) {
        return ApiResponse.ok(service.trainerOptions(principal.getGymId()));
    }
}
