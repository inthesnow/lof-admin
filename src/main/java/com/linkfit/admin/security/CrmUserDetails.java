package com.linkfit.admin.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CrmUserDetails implements UserDetails {

    private final String id;
    private final String branchCode;
    private final String username;
    private final Long gymId;
    private final String role;

    /** 앱 WebView 전용 제한 세션이면 "report". 평소 관리자 로그인에서는 null. */
    private final String scope;

    /** scope=report일 때 이 세션이 볼 수 있는 유일한 트레이너(users.user_id). */
    private final String reportTrainerId;

    public CrmUserDetails(String id, String branchCode, String username, Long gymId, String role) {
        this(id, branchCode, username, gymId, role, null, null);
    }

    public CrmUserDetails(String id, String branchCode, String username, Long gymId, String role,
                          String scope, String reportTrainerId) {
        this.id              = id;
        this.branchCode      = branchCode;
        this.username        = username;
        this.gymId           = gymId;
        this.role            = role;
        this.scope           = scope;
        this.reportTrainerId = reportTrainerId;
    }

    public String getId()         { return id; }
    public String getBranchCode() { return branchCode; }
    public Long   getGymId()      { return gymId; }
    public String getRole()       { return role; }
    public String getScope()      { return scope; }

    /** 리포트 전용 세션이면 그 트레이너 id, 평소 관리자 세션이면 null. */
    public String getReportTrainerId() {
        return isReportScope() ? reportTrainerId : null;
    }

    public boolean isReportScope() {
        return JwtUtil.SCOPE_REPORT.equals(scope);
    }

    @Override public String getUsername() { return username; }
    @Override public String getPassword() { return ""; }
    @Override public boolean isAccountNonExpired()     { return true; }
    @Override public boolean isAccountNonLocked()      { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled()               { return true; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()));
    }
}
