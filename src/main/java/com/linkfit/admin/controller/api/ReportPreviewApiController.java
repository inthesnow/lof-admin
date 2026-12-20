package com.linkfit.admin.controller.api;

import com.linkfit.admin.common.ApiResponse;
import com.linkfit.admin.security.CrmUserDetails;
import com.linkfit.admin.service.ReportPreviewService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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

    private final ReportPreviewService service;

    public ReportPreviewApiController(ReportPreviewService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> preview(
            @AuthenticationPrincipal CrmUserDetails principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baseDate,
            @RequestParam(required = false, defaultValue = "monthly") String range) {

        LocalDate base = baseDate != null ? baseDate : LocalDate.now();
        // 트레이너 스코프는 요청 파라미터가 아니라 토큰에서만 온다 — 앱 세션이 trainerId를
        // 바꿔 다른 트레이너의 담당 회원을 들여다볼 수 있으면 안 된다. 관리자 세션은
        // null이라 기존처럼 지점 전체를 받고 화면단에서 추린다.
        return ApiResponse.ok(service.build(principal.getGymId(), base, range,
                                            principal.getReportTrainerId()));
    }

    /**
     * 리포트 선택 메뉴(플로팅 버튼 → 트레이너별 리포트 보기)가 쓰는 트레이너 목록.
     * 리포트 본문과 같은 스키마·같은 지점 스코핑·같은 이름 마스킹 규칙을 따른다.
     */
    @GetMapping("/trainers")
    public ApiResponse<List<Map<String, Object>>> trainers(
            @AuthenticationPrincipal CrmUserDetails principal) {
        return ApiResponse.ok(service.trainerOptions(principal.getGymId()));
    }
}
