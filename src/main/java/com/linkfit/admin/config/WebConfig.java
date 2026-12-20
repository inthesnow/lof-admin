package com.linkfit.admin.config;

import com.linkfit.admin.security.LockedCategoryInterceptor;
import com.linkfit.admin.security.MustChangePasswordInterceptor;
import com.linkfit.admin.security.ReportScopeInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final MustChangePasswordInterceptor mustChangePasswordInterceptor;
    private final LockedCategoryInterceptor lockedCategoryInterceptor;
    private final ReportScopeInterceptor reportScopeInterceptor;

    public WebConfig(MustChangePasswordInterceptor mustChangePasswordInterceptor,
                      LockedCategoryInterceptor lockedCategoryInterceptor,
                      ReportScopeInterceptor reportScopeInterceptor) {
        this.mustChangePasswordInterceptor = mustChangePasswordInterceptor;
        this.lockedCategoryInterceptor = lockedCategoryInterceptor;
        this.reportScopeInterceptor = reportScopeInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 앱 리포트 세션은 경로 자체가 좁으므로 가장 먼저 거른다
        registry.addInterceptor(reportScopeInterceptor).addPathPatterns("/**");
        // 최초 로그인 강제 변경 게이트가 카테고리 잠금보다 먼저 걸려야 한다
        registry.addInterceptor(mustChangePasswordInterceptor).addPathPatterns("/**");
        registry.addInterceptor(lockedCategoryInterceptor).addPathPatterns("/**");
    }
}
