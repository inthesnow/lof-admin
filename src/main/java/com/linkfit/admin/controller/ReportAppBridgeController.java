package com.linkfit.admin.controller;

import com.linkfit.admin.domain.CrmUser;
import com.linkfit.admin.mapper.CrmUserMapper;
import com.linkfit.admin.security.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

/**
 * 앱(WebView)에서 트레이너 리포트를 여는 진입점.
 *
 * <p>앱은 CRM 로그인 정보를 모른다 — 대신 자기가 들고 있는 앱 JWT를 Authorization 헤더로
 * 실어 이 경로를 연다. 여기서 그 토큰을 lof-backend {@code GET /api/users/me}로 검증해
 * (두 서버의 JWT 시크릿이 같다는 보장이 없으므로 직접 파싱하지 않는다) 받은
 * {@code profile.loginId}(= {@code users.user_id})로 {@code crm_users.app_user_id}를 찾고,
 * 그 계정이 활성 트레이너일 때만 <b>리포트 전용 스코프</b> 쿠키를 발급한다.
 *
 * <p>스코프를 따로 두는 이유는 트레이너 CRM 계정으로 그냥 로그인시키면 역할 기반 인가가 없어
 * (CLAUDE.md 알려진 이슈 2) 회원·매출·설정까지 전부 열리기 때문이다. 발급한 쿠키는
 * {@code ReportScopeInterceptor}가 리포트 경로 밖에서 전부 막는다.
 *
 * <p>원천 데이터에는 쓰지 않는다 — 이 경로는 SELECT와 쿠키 발급만 한다.
 */
@Controller
public class ReportAppBridgeController {

    private static final Logger log = LoggerFactory.getLogger(ReportAppBridgeController.class);

    /** 앱 화면용이라 짧게 — 만료되면 앱이 다시 열면서 자동으로 재발급된다. */
    private static final long REPORT_TOKEN_TTL_MS = 2 * 60 * 60 * 1000L;

    private final JwtUtil jwtUtil;
    private final CrmUserMapper crmUserMapper;
    private final String cookieName;
    private final RestClient backend;

    public ReportAppBridgeController(JwtUtil jwtUtil,
                                      CrmUserMapper crmUserMapper,
                                      @Value("${app.jwt.cookie-name}") String cookieName,
                                      @Value("${app.backend.base-url}") String backendBaseUrl) {
        this.jwtUtil = jwtUtil;
        this.crmUserMapper = crmUserMapper;
        this.cookieName = cookieName;
        this.backend = RestClient.builder().baseUrl(backendBaseUrl).build();
    }

    @GetMapping("/report-preview/app")
    public String enter(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
                        HttpServletResponse response) {

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return deny("앱 인증 정보가 없습니다.");
        }

        String loginId = resolveAppLoginId(authorization);
        if (loginId == null) {
            return deny("앱 로그인 정보를 확인하지 못했습니다. 앱에서 다시 로그인해주세요.");
        }

        Optional<CrmUser> found = crmUserMapper.findByAppUserId(loginId);
        if (found.isEmpty()) {
            return deny("이 계정으로 등록된 트레이너 정보가 없습니다.");
        }
        CrmUser user = found.get();
        if (!"trainer".equals(user.getRole()) || !user.isActive()) {
            return deny("트레이너 계정만 리포트를 볼 수 있습니다.");
        }

        String token = jwtUtil.generateReportToken(
                user.getId(), user.getBranchCode(), user.getUsername(),
                user.getGymId(), loginId, REPORT_TOKEN_TTL_MS);

        Cookie cookie = new Cookie(cookieName, token);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge((int) (REPORT_TOKEN_TTL_MS / 1000));
        response.addCookie(cookie);

        return "redirect:/report-preview?app=1&view=trainer&trainerId="
                + URLEncoder.encode(loginId, StandardCharsets.UTF_8);
    }

    /** lof-backend에 물어보고 앱 로그인 id(users.user_id)를 돌려준다. 실패하면 null. */
    private String resolveAppLoginId(String authorization) {
        try {
            Map<?, ?> body = backend.get()
                    .uri("/api/users/me")
                    .header(HttpHeaders.AUTHORIZATION, authorization)
                    .retrieve()
                    .body(Map.class);
            if (body == null) return null;
            Object data = body.get("data");
            if (!(data instanceof Map<?, ?> dataMap)) return null;
            Object profile = dataMap.get("profile");
            if (!(profile instanceof Map<?, ?> profileMap)) return null;
            Object loginId = profileMap.get("loginId");
            return (loginId == null || loginId.toString().isBlank()) ? null : loginId.toString();
        } catch (Exception e) {
            // 토큰 자체가 유효하지 않으면 401/403이 그대로 예외로 올라온다 — 정상적인 거절 경로다.
            log.warn("앱 토큰 검증 실패: {}", e.toString());
            return null;
        }
    }

    // 쿠키를 지우지는 않는다 — 관리자가 실수로 이 URL을 열면(헤더 없음) 멀쩡한 CRM 세션까지
    // 로그아웃돼 버린다. 리다이렉트 뷰가 상태코드를 덮어쓰므로 401을 세팅해도 소용없어서,
    // 사유만 쿼리로 넘겨 로그인 화면이 보여주게 한다.
    private String deny(String message) {
        return "redirect:/login?reportAppError=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
    }
}
