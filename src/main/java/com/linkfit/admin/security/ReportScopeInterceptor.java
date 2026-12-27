package com.linkfit.admin.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.List;

/**
 * 앱(WebView)에서 들어온 리포트 전용 세션(scope=report)이 리포트 밖으로 나가지 못하게 막는다.
 *
 * <p>이 저장소는 아직 역할 기반 인가가 없어서(CLAUDE.md 알려진 이슈 2) CRM 세션 하나면 회원·매출·
 * 설정까지 전부 열린다. 트레이너에게 그 세션을 그대로 줄 수는 없으므로, 앱용 토큰에는 scope를
 * 박고 여기서 경로를 허용 목록으로 좁힌다. 잠금 카테고리(2차 비밀번호)는 본인이 설정·변경할 수
 * 있어 벽이 못 되지만, 이 검사는 토큰 자체의 성격이라 클라이언트가 우회할 수 없다.
 *
 * <p>허용 목록에 TODO 설정 API({@code /api/report-preview/todo-templates})와 트레이너 목록
 * ({@code /api/report-preview/trainers})은 <b>넣지 않는다</b> — 둘 다 지점 관리자용이다.
 */
@Component
public class ReportScopeInterceptor implements HandlerInterceptor {

    /** 앱에서도 호출해야 하는 유일한 /api/report-preview 하위 경로 — 본인 TODO 완료 체크. */
    private static final String TODO_CHECK_PATH = "/api/report-preview/todos/check";

    /** 대면 및 TM 기록(저장·회원별 이력) — 담당 회원 확인은 컨트롤러/서비스가 토큰 기준으로 한다.
     *  관리자 업무 보고({@code /contacts/report})는 정확히 일치하지 않으므로 여기서 막힌다. */
    private static final String CONTACTS_PATH = "/api/report-preview/contacts";

    /** 정확히 이 경로이거나 이 경로 + "/..."인 요청만 통과시킨다. */
    private static final List<String> ALLOWED = List.of(
            "/report-preview",
            "/report-preview/app",
            // 진입이 거절됐을 때 사유를 띄우는 화면 — 막으면 옛 리포트 쿠키가 남아 있는 한
            // 거절 메시지가 리포트로 튕겨 나가 영영 보이지 않는다.
            "/login",
            "/api/report-preview",
            "/api/auth/logout",
            "/css", "/js", "/image", "/favicon.svg", "/error");

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                              Object handler) throws Exception {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CrmUserDetails principal)) {
            return true;   // 인증 자체가 없으면 기존 보안 설정이 판단한다
        }
        if (!principal.isReportScope()) {
            return true;
        }

        String path = request.getRequestURI();
        boolean allowed = ALLOWED.stream()
                .anyMatch(p -> path.equals(p) || path.startsWith(p + "/"));

        // /api/report-preview 하위의 관리자용 엔드포인트는 접두어로는 통과해버리므로 따로 막되,
        // 본인 TODO 체크는 앱에서도 해야 하므로 그 한 경로만 예외로 연다.
        if (path.startsWith("/api/report-preview/")) {
            allowed = TODO_CHECK_PATH.equals(path) || CONTACTS_PATH.equals(path);
        }

        if (allowed) {
            return true;
        }

        if (path.startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"이 세션은 리포트만 볼 수 있습니다.\",\"data\":null}");
        } else {
            response.sendRedirect("/report-preview");
        }
        return false;
    }
}
