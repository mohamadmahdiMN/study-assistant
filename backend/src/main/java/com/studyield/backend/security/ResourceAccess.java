package com.studyield.backend.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

public final class ResourceAccess {
    private ResourceAccess() {}

    public static void requireOwner(UUID ownerId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || ownerId == null || !ownerId.toString().equals(authentication.getName())) {
            // Use the same response for missing and inaccessible resources.
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
        }
    }
}
