package com.linkfit.admin.controller.api;

import com.linkfit.admin.common.ApiResponse;
import com.linkfit.admin.domain.ReportTodoTemplate;
import com.linkfit.admin.security.CrmUserDetails;
import com.linkfit.admin.service.ReportTodoTemplateService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 매일 반복 TODO 항목 — 플로팅 버튼의 "TODO 리스트 설정" 팝업이 쓴다.
 *
 * <p>경로를 {@code /api/report-preview/} 아래에 둔 건 의도적이다 —
 * {@code LockableCategories}의 {@code report-preview} 카테고리가 접두어로 매칭하므로,
 * 2차 비밀번호 잠금과 직원(employee) 계정 차단이 리포트 화면과 똑같이 걸린다.
 *
 * <p>지점은 항상 {@code principal.getGymId()}로 고정한다(요청 본문의 지점 id를 받지 않는다).
 */
@RestController
@RequestMapping("/api/report-preview/todo-templates")
public class ReportTodoTemplateApiController {

    private final ReportTodoTemplateService service;

    public ReportTodoTemplateApiController(ReportTodoTemplateService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<ReportTodoTemplate>> list(@AuthenticationPrincipal CrmUserDetails principal) {
        return ApiResponse.ok(service.findAll(principal.getGymId()));
    }

    @PostMapping
    public ApiResponse<ReportTodoTemplate> add(@AuthenticationPrincipal CrmUserDetails principal,
                                               @RequestBody Map<String, Object> body) {
        try {
            String title = body.get("title") == null ? null : String.valueOf(body.get("title"));
            return ApiResponse.ok(service.add(principal.getGymId(), title));
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @PatchMapping("/{id}")
    public ApiResponse<Void> update(@AuthenticationPrincipal CrmUserDetails principal,
                                    @PathVariable Long id,
                                    @RequestBody Map<String, Object> body) {
        try {
            if (body.containsKey("enabled")) {
                service.setEnabled(principal.getGymId(), id, Boolean.TRUE.equals(body.get("enabled")));
            }
            if (body.containsKey("title")) {
                service.rename(principal.getGymId(), id,
                        body.get("title") == null ? null : String.valueOf(body.get("title")));
            }
            return ApiResponse.ok();
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@AuthenticationPrincipal CrmUserDetails principal,
                                    @PathVariable Long id) {
        try {
            service.remove(principal.getGymId(), id);
            return ApiResponse.ok();
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(e.getMessage());
        }
    }
}
