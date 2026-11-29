package com.habitat.server.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * The single place that reads who the authenticated caller is - the security-context counterpart
 * of UserClock's "what is today". Keeps callers (HabitService) free of a userId parameter on
 * every method.
 */
@Component
public class CurrentUser {
    public Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new IllegalStateException("No authenticated user in the current request context");
        }
        return principal.getId();
    }
}
