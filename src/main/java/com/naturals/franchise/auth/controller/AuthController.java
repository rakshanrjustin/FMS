package com.naturals.franchise.auth.controller;

import com.naturals.franchise.auth.dto.request.ActivateRequest;
import com.naturals.franchise.auth.dto.request.CreateUserRequest;
import com.naturals.franchise.auth.dto.request.ForgotPasswordRequest;
import com.naturals.franchise.auth.dto.request.LoginRequest;
import com.naturals.franchise.auth.dto.request.MfaEnableRequest;
import com.naturals.franchise.auth.dto.request.MfaVerifyRequest;
import com.naturals.franchise.auth.dto.request.RefreshRequest;
import com.naturals.franchise.auth.dto.request.LogoutRequest;
import com.naturals.franchise.auth.dto.request.RegisterRequest;
import com.naturals.franchise.auth.dto.request.ResetPasswordRequest;
import com.naturals.franchise.auth.dto.response.LoginResponse;
import com.naturals.franchise.auth.dto.response.MfaSetupResponse;
import com.naturals.franchise.auth.dto.response.TokenResponse;
import com.naturals.franchise.auth.security.CustomUserDetails;
import com.naturals.franchise.auth.security.JwtTokenProvider;
import com.naturals.franchise.auth.service.AuthService;
import com.naturals.franchise.auth.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest req) {
        CreateUserRequest createReq = new CreateUserRequest();
        createReq.setFullName(req.getFullName());
        createReq.setEmail(req.getEmail());
        createReq.setPhoneNumber(req.getPhoneNumber());
        createReq.setRoleNames(Set.of("FRANCHISEE"));
        userService.createUser(createReq);
        return ResponseEntity.ok(Map.of(
            "message", "Account created. Check your email for the activation link."));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletRequest httpRequest) {
        LoginResponse response = authService.login(request,
            extractClientIp(httpRequest),
            httpRequest.getHeader("User-Agent"));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/mfa/verify")
    public ResponseEntity<TokenResponse> verifyMfa(
            @Valid @RequestBody MfaVerifyRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        TokenResponse response = authService.verifyMfa(userDetails.getUserId(), request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        TokenResponse response = authService.refreshTokens(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            @Valid @RequestBody LogoutRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        authService.logout(request.getRefreshToken(), userDetails.getUserId());
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    @PostMapping("/activate")
    public ResponseEntity<Map<String, String>> activate(@Valid @RequestBody ActivateRequest request) {
        authService.activate(request);
        return ResponseEntity.ok(Map.of("message", "Account activated. You may now log in."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        // Same response whether the email exists or not — prevents enumeration
        return ResponseEntity.ok(Map.of(
            "message", "If an account with that email exists, a password reset link has been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully. Please log in."));
    }

    @GetMapping("/mfa/setup")
    public ResponseEntity<MfaSetupResponse> getMfaSetup(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        MfaSetupResponse setup = authService.getMfaSetup(userDetails.getUserId());
        return ResponseEntity.ok(setup);
    }

    @PostMapping("/mfa/enable")
    public ResponseEntity<?> enableMfa(
            @Valid @RequestBody MfaEnableRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean issueTokens = userDetails.isPreAuth()
            && JwtTokenProvider.TYPE_MFA_SETUP_REQUIRED.equals(userDetails.getPreAuthType());
        TokenResponse tokens = authService.enableMfa(userDetails.getUserId(), request, issueTokens);
        if (tokens != null) {
            return ResponseEntity.ok(tokens);
        }
        return ResponseEntity.ok(Map.of("message", "MFA enabled successfully"));
    }

    // ── IP extraction ────────────────────────────────────────────────────────

    /**
     * Reads the client IP from X-Forwarded-For (leftmost value = original client),
     * falling back to request.getRemoteAddr().
     *
     * SECURITY NOTE: X-Forwarded-For is only reliable when the load balancer is
     * trusted infrastructure that sets/overrides this header. A client reaching
     * the server directly can spoof it. Ensure all external traffic enters through
     * a trusted LB that controls this header before trusting it here.
     */
    private String extractClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].strip();
        }
        return request.getRemoteAddr();
    }
}
