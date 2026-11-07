package com.studyield.backend.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class ResourceAccessTest {
    @AfterEach
    void clearAuthentication() { SecurityContextHolder.clearContext(); }

    @Test
    void ownerCanAccessTheirResource() {
        UUID owner = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(owner.toString(), null));
        assertThatCode(() -> ResourceAccess.requireOwner(owner)).doesNotThrowAnyException();
    }

    @Test
    void anotherUserCannotAccessTheResource() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(UUID.randomUUID().toString(), null));
        assertThatThrownBy(() -> ResourceAccess.requireOwner(UUID.randomUUID()))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void anonymousAccessIsRejected() {
        assertThatThrownBy(() -> ResourceAccess.requireOwner(UUID.randomUUID())).isInstanceOf(ResponseStatusException.class);
    }
}
