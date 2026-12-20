package com.linkfit.admin.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private final SecretKey secretKey;
    private final long expiration;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") long expiration) {
        this.secretKey  = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiration = expiration;
    }

    public String generateToken(String userId, String branchCode, String username, String role, Long gymId) {
        return Jwts.builder()
                .subject(userId)
                .claim("branchCode", branchCode)
                .claim("username",   username)
                .claim("role",       role)
                .claim("gymId",      gymId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(secretKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String getSubject(String token) {
        return parseClaims(token).getSubject();
    }

    public String getRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    public Long getGymId(String token) {
        return parseClaims(token).get("gymId", Long.class);
    }

    public String getBranchCode(String token) {
        return parseClaims(token).get("branchCode", String.class);
    }

    public String getUsername(String token) {
        return parseClaims(token).get("username", String.class);
    }

    // ── 앱(WebView) 전용 리포트 세션 토큰 ──
    // 트레이너가 앱에서 자기 리포트만 보도록 발급하는 제한 토큰이다. 같은 crm_token 쿠키를
    // 쓰지만 scope=report가 박혀 있어 ReportScopeInterceptor가 리포트 외 경로를 전부 막는다.
    // 관리자 로그인 토큰과 섞이지 않도록 발급 경로(/report-preview/app)도 하나뿐이다.
    public static final String SCOPE_REPORT = "report";

    public String generateReportToken(String crmUserId, String branchCode, String username,
                                      Long gymId, String trainerId, long ttlMs) {
        return Jwts.builder()
                .subject(crmUserId)
                .claim("branchCode", branchCode)
                .claim("username",   username)
                .claim("role",       "trainer")
                .claim("gymId",      gymId)
                .claim("scope",      SCOPE_REPORT)
                .claim("trainerId",  trainerId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ttlMs))
                .signWith(secretKey)
                .compact();
    }

    public String getScope(String token) {
        return parseClaims(token).get("scope", String.class);
    }

    public String getTrainerId(String token) {
        return parseClaims(token).get("trainerId", String.class);
    }

    // ── 카테고리 잠금 해제 토큰 (2차 비밀번호 검증 성공 시 발급, 10분 한도) ──
    public static final String UNLOCK_COOKIE_NAME = "crm_unlock";
    private static final long UNLOCK_TOKEN_TTL_MS = 10 * 60 * 1000L;

    public String generateUnlockToken(String userId, String category) {
        return Jwts.builder()
                .subject(userId)
                .claim("category", category)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + UNLOCK_TOKEN_TTL_MS))
                .signWith(secretKey)
                .compact();
    }

    public String getUnlockCategory(String token) {
        return parseClaims(token).get("category", String.class);
    }
}
