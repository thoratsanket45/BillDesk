package com.billdesk.config;

import com.billdesk.model.UserRole;
import com.billdesk.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class OnboardingInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return true;
        }

        if (details.getRole() == UserRole.ADMIN) {
            return true;
        }

        if (details.getBusinessId() == null) {
            String uri = request.getRequestURI();
            if (!uri.startsWith("/onboarding") && !uri.startsWith("/logout")) {
                response.sendRedirect("/onboarding/business");
                return false;
            }
        }
        return true;
    }
}
