package com.linkfit.admin.controller.api;

import com.linkfit.admin.common.ApiResponse;
import com.linkfit.admin.domain.Consult;
import com.linkfit.admin.security.CrmUserDetails;
import com.linkfit.admin.service.ConsultService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/consults")
public class ConsultApiController {

    private static final Logger log = LoggerFactory.getLogger(ConsultApiController.class);

    private final ConsultService consultService;

    public ConsultApiController(ConsultService consultService) {
        this.consultService = consultService;
    }

    @GetMapping
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "") String type,
            @RequestParam(defaultValue = "") String yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] GET /api/consults - type={}, yearMonth={}, page={}", type, yearMonth, page);
        Long gymId = principal.getGymId();
        return ApiResponse.ok(Map.of(
            "consults", consultService.findAll(type, yearMonth, page, size, gymId),
            "total", consultService.count(type, yearMonth, gymId)
        ));
    }

    // 앱에서 들어온 상담 신청 중 아직 결과를 정하지 않은 건수(사이드바 '상담 관리' 배지).
    @GetMapping("/app-request-count")
    public ApiResponse<Long> appRequestCount(@AuthenticationPrincipal CrmUserDetails principal) {
        return ApiResponse.ok(consultService.countAppRequests(principal.getGymId()));
    }

    private static final Set<String> RESULTS = Set.of("REGISTERED", "PENDING", "NO_SHOW");

    // 상담 결과만 바꾼다 — 앱 신청 건 처리용(이름·연락처 등 원래 내용은 그대로 둔다).
    @PatchMapping("/{id}/result")
    public ResponseEntity<ApiResponse<Void>> updateResult(@PathVariable Long id,
                                                          @RequestBody Map<String, String> body,
                                                          @AuthenticationPrincipal CrmUserDetails principal) {
        String result = body.get("result");
        if (!RESULTS.contains(result)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("상담 결과를 선택해주세요."));
        }
        String staffName = body.get("staffName");
        if (staffName != null && staffName.length() > 50) {
            return ResponseEntity.badRequest().body(ApiResponse.error("담당자 이름은 50자까지 입력할 수 있습니다."));
        }
        if (!consultService.updateResult(id, result, staffName, principal.getGymId())) {
            return ResponseEntity.status(404).body(ApiResponse.error("상담 내역을 찾을 수 없습니다."));
        }
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Consult>> get(@PathVariable Long id,
                                                      @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] GET /api/consults/{id} - id={}", id);
        return consultService.findById(id, principal.getGymId())
            .map(c -> ResponseEntity.ok(ApiResponse.ok(c)))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ApiResponse<Consult> createNew(@RequestBody Consult consult,
                                           @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] POST /api/consults");
        return ApiResponse.ok(consultService.saveNew(consult, principal.getGymId()));
    }

    @PostMapping("/existing")
    public ApiResponse<Consult> createExisting(@RequestBody Consult consult,
                                                @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] POST /api/consults/existing");
        return ApiResponse.ok(consultService.saveExisting(consult, principal.getGymId()));
    }

    @PutMapping("/{id}")
    public ApiResponse<Consult> update(@PathVariable Long id, @RequestBody Consult consult,
                                        @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] PUT /api/consults/{id} - id={}", id);
        return ApiResponse.ok(consultService.update(id, consult, principal.getGymId()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id, @AuthenticationPrincipal CrmUserDetails principal) {
        log.info("[Consult] DELETE /api/consults/{id} - id={}", id);
        consultService.delete(id, principal.getGymId());
        return ApiResponse.ok();
    }
}
