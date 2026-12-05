package com.billdesk.security;

import com.billdesk.exception.TenantAccessDeniedException;
import com.billdesk.model.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class TenantContext {

    public Optional<CustomUserDetails> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof CustomUserDetails details)) {
            return Optional.empty();
        }
        return Optional.of(details);
    }

    public Long requireBusinessId() {
        CustomUserDetails user = getCurrentUser()
                .orElseThrow(() -> new TenantAccessDeniedException("Authentication required"));
        if (user.getRole() == UserRole.ADMIN) {
            throw new TenantAccessDeniedException("Admin account is not bound to a business tenant");
        }
        if (user.getBusinessId() == null) {
            throw new TenantAccessDeniedException("Business onboarding is not completed");
        }
        return user.getBusinessId();
    }

    public Long requireUserId() {
        return getCurrentUser()
                .map(CustomUserDetails::getUserId)
                .orElseThrow(() -> new TenantAccessDeniedException("Authentication required"));
    }
}
