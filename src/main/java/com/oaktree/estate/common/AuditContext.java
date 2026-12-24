package com.oaktree.estate.common;

import com.oaktree.estate.domain.AuditableEntity;
import com.oaktree.estate.security.AccountPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

public final class AuditContext {

    public static final String SYSTEM = "system";

    private AuditContext() {
    }

    public static String currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountPrincipal principal) {
            String actor = principal.getActor();
            if (actor != null && !actor.isBlank()) {
                return actor;
            }
        }
        return SYSTEM;
    }

    public static void touch(AuditableEntity entity) {
        entity.setUpdatedBy(currentActor());
        entity.setUpdatedAt(LocalDateTime.now());
    }
}
