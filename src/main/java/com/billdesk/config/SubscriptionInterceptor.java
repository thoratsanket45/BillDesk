package com.billdesk.config;

import com.billdesk.model.UserRole;
import com.billdesk.security.CustomUserDetails;
import com.billdesk.service.SubscriptionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SubscriptionInterceptor implements HandlerInterceptor {

    private final SubscriptionService subscriptionService;

    public SubscriptionInterceptor(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return true;
        }
        if (details.getRole() == UserRole.ADMIN || details.getBusinessId() == null) {
            return true;
        }

        if (!subscriptionService.isSubscriptionActive(details.getBusinessId())) {
            response.sendRedirect("/subscription/renew");
            return false;
        }
        return true;
    }
}
