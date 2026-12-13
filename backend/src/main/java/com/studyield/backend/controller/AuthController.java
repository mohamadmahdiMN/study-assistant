package com.studyield.backend.controller;

import com.studyield.backend.dto.AuthDtos.AuthResponse;
import com.studyield.backend.dto.AuthDtos.LoginRequest;
import com.studyield.backend.dto.AuthDtos.RegisterRequest;
import com.studyield.backend.dto.AuthDtos.TokenDto;
import com.studyield.backend.security.JwtTokenProvider;
import com.studyield.backend.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@CrossOrigin
@SuppressWarnings("null")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(AuthService authService, JwtTokenProvider tokenProvider) {
        this.authService = authService;
        this.tokenProvider = tokenProvider;
    }

    @org.springframework.beans.factory.annotation.Autowired private com.studyield.backend.service.AccountLinks links;

    @PostMapping("/forgot-password")
    public void forgot(@RequestBody Map<String,String> body) { links.send(body.get("email"),true); }

    @PostMapping("/reset-password")
    public void reset(@RequestBody Map<String,String> body) { links.redeem(body.get("token"),true,body.get("password")); }

    @PostMapping("/verify-email")
    public void verify(@RequestBody Map<String,String> body) { links.redeem(body.get("token"),false,null); }

    @PostMapping("/resend-verification")
    public void resend(java.security.Principal principal) {
        links.send(authService.email(UUID.fromString(principal.getName())),false);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@jakarta.validation.Valid @RequestBody @NonNull RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody @NonNull LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(org.springframework.security.core.Authentication authentication,
            @RequestBody com.studyield.backend.dto.AuthDtos.ChangePasswordRequest request) {
        authService.changePassword(UUID.fromString(authentication.getName()), request.getOldPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.ok().build();
    }

    /**
     * Refresh an access token. The frontend sends {refreshToken}; since this
     * app issues a single self-contained JWT (used as both tokens), we validate
     * the presented token and mint a fresh one when it is still verifiable.
     */
    @PostMapping("/refresh")
    public ResponseEntity<TokenDto> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body != null ? body.get("refreshToken") : null;
        if (refreshToken == null || refreshToken.isBlank() || !tokenProvider.validateToken(refreshToken)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        UUID userId = tokenProvider.getUserIdFromJWT(refreshToken);
        String email = tokenProvider.getEmailFromJWT(refreshToken);
        String fresh = tokenProvider.generateToken(userId, email);
        return ResponseEntity.ok(new TokenDto(fresh, fresh, 86400000L));
    }
}
