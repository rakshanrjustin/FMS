package com.naturals.franchise.auth.service;

import com.naturals.franchise.auth.dto.request.LoginRequest;
import com.naturals.franchise.auth.dto.request.RefreshRequest;
import com.naturals.franchise.auth.dto.response.LoginResponse;
import com.naturals.franchise.auth.dto.response.TokenResponse;
import com.naturals.franchise.auth.entity.RefreshToken;
import com.naturals.franchise.auth.entity.Role;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.entity.UserActionToken;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.exception.AccountLockedException;
import com.naturals.franchise.auth.exception.InvalidCredentialsException;
import com.naturals.franchise.auth.exception.InvalidTokenException;
import com.naturals.franchise.auth.repository.RefreshTokenRepository;
import com.naturals.franchise.auth.repository.UserActionTokenRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.security.JwtTokenProvider;
import com.naturals.franchise.auth.service.impl.AuthServiceImpl;
import com.naturals.franchise.auth.service.impl.TokenHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

    @Mock UserRepository userRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock UserActionTokenRepository actionTokenRepository;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock TotpService totpService;
    @Mock EncryptionService encryptionService;
    @Mock AuditService auditService;
    @Mock EmailService emailService;
    @Mock TokenHelper tokenHelper;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private AuthServiceImpl authService;

    private static final int MAX_ATTEMPTS = 5;
    private static final int LOCKOUT_MINUTES = 15;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(
            userRepository, refreshTokenRepository, actionTokenRepository,
            jwtTokenProvider, passwordEncoder, totpService, encryptionService,
            auditService, emailService, tokenHelper,
            MAX_ATTEMPTS, LOCKOUT_MINUTES, 604800L, "Naturals FMS Test"
        );
    }

    // ── Account lockout logic ─────────────────────────────────────────────────

    @Test
    @DisplayName("Login fails immediately when account is locked")
    void login_accountLocked_throws() {
        User user = activeUser("test@example.com");
        user.setLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(10));
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        LoginRequest req = loginRequest("test@example.com", "anypassword");
        assertThatThrownBy(() -> authService.login(req, "127.0.0.1", "agent"))
            .isInstanceOf(AccountLockedException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Failed login increments attempt counter")
    void login_wrongPassword_incrementsCounter() {
        User user = activeUser("test@example.com");
        user.setPasswordHash(passwordEncoder.encode("correct"));
        user.setFailedLoginAttempts(0);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        LoginRequest req = loginRequest("test@example.com", "wrong");
        assertThatThrownBy(() -> authService.login(req, "127.0.0.1", "agent"))
            .isInstanceOf(InvalidCredentialsException.class);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getFailedLoginAttempts()).isEqualTo(1);
        assertThat(captor.getValue().getLockedUntil()).isNull();
    }

    @Test
    @DisplayName("Account locks after maxFailedAttempts consecutive failures")
    void login_maxAttemptsReached_locksAccount() {
        User user = activeUser("test@example.com");
        user.setPasswordHash(passwordEncoder.encode("correct"));
        user.setFailedLoginAttempts(MAX_ATTEMPTS - 1); // one more will tip it over
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        LoginRequest req = loginRequest("test@example.com", "wrong");
        assertThatThrownBy(() -> authService.login(req, "127.0.0.1", "agent"))
            .isInstanceOf(InvalidCredentialsException.class);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getFailedLoginAttempts()).isEqualTo(MAX_ATTEMPTS);
        assertThat(saved.getLockedUntil()).isNotNull();
        assertThat(saved.getLockedUntil()).isAfter(LocalDateTime.now(ZoneOffset.UTC));
    }

    @Test
    @DisplayName("Successful login resets failed-attempt counter to zero")
    void login_success_resetsCounter() {
        User user = activeUser("test@example.com");
        user.setPasswordHash(passwordEncoder.encode("correct"));
        user.setFailedLoginAttempts(3);
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateAccessToken(any(), any(), any())).thenReturn("access");
        when(jwtTokenProvider.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            t.setId(1L);
            return t;
        });

        authService.login(loginRequest("test@example.com", "correct"), "127.0.0.1", "agent");

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getFailedLoginAttempts()).isEqualTo(0);
        assertThat(captor.getValue().getLockedUntil()).isNull();
    }

    @Test
    @DisplayName("Login with unknown email gives same exception as wrong password")
    void login_unknownEmail_sameException() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(
            loginRequest("nobody@example.com", "pass"), "127.0.0.1", "agent"))
            .isInstanceOf(InvalidCredentialsException.class);
    }

    // ── Refresh token rotation and theft detection ────────────────────────────

    @Test
    @DisplayName("Valid refresh token is rotated: old revoked, new issued")
    void refresh_validToken_rotated() {
        String rawOld = "raw-old-token";
        String hashOld = TokenHelper.sha256Hex(rawOld);

        RefreshToken existing = new RefreshToken();
        existing.setId(10L);
        existing.setUserId(1L);
        existing.setTokenHash(hashOld);
        existing.setFamilyId("family-1");
        existing.setRevoked(false);
        existing.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(7));

        User user = activeUser("user@example.com");
        user.setId(1L);

        when(refreshTokenRepository.findByTokenHash(hashOld)).thenReturn(Optional.of(existing));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(jwtTokenProvider.generateAccessToken(any(), any(), any())).thenReturn("new-access");
        when(jwtTokenProvider.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> {
            RefreshToken t = inv.getArgument(0);
            if (t.getId() == null) t.setId(99L);
            return t;
        });

        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(rawOld);

        TokenResponse resp = authService.refreshTokens(req);

        assertThat(resp.getAccessToken()).isEqualTo("new-access");
        assertThat(resp.getRefreshToken()).isNotNull().isNotEqualTo(rawOld);

        // Old token must be revoked and linked to the new one
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, times(2)).save(captor.capture());
        List<RefreshToken> saved = captor.getAllValues();
        RefreshToken newToken = saved.get(0);
        RefreshToken oldRevoked = saved.get(1);
        assertThat(newToken.getFamilyId()).isEqualTo("family-1");
        assertThat(oldRevoked.isRevoked()).isTrue();
        assertThat(oldRevoked.getReplacedByTokenId()).isEqualTo(newToken.getId());
    }

    @Test
    @DisplayName("Presenting a revoked refresh token revokes entire family (theft detection)")
    void refresh_revokedToken_revokesFamily() {
        String rawRevoked = "already-revoked";
        String hashRevoked = TokenHelper.sha256Hex(rawRevoked);

        RefreshToken revoked = new RefreshToken();
        revoked.setId(5L);
        revoked.setUserId(1L);
        revoked.setTokenHash(hashRevoked);
        revoked.setFamilyId("family-stolen");
        revoked.setRevoked(true);

        RefreshToken active1 = new RefreshToken(); active1.setId(6L); active1.setRevoked(false);
        RefreshToken active2 = new RefreshToken(); active2.setId(7L); active2.setRevoked(false);

        when(refreshTokenRepository.findByTokenHash(hashRevoked)).thenReturn(Optional.of(revoked));
        when(refreshTokenRepository.findByFamilyIdAndRevokedFalse("family-stolen"))
            .thenReturn(List.of(active1, active2));

        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(rawRevoked);

        assertThatThrownBy(() -> authService.refreshTokens(req))
            .isInstanceOf(InvalidTokenException.class);

        // Both active tokens in the family must be revoked
        ArgumentCaptor<List<RefreshToken>> captor = ArgumentCaptor.forClass(List.class);
        verify(refreshTokenRepository).saveAll(captor.capture());
        List<RefreshToken> revokedFamily = captor.getValue();
        assertThat(revokedFamily).allMatch(RefreshToken::isRevoked);
        assertThat(revokedFamily).hasSize(2);
    }

    @Test
    @DisplayName("Presenting an expired refresh token throws TokenExpiredException")
    void refresh_expiredToken_throws() {
        String raw = "expired-token";
        String hash = TokenHelper.sha256Hex(raw);

        RefreshToken expired = new RefreshToken();
        expired.setTokenHash(hash);
        expired.setRevoked(false);
        expired.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC).minusHours(1));

        when(refreshTokenRepository.findByTokenHash(hash)).thenReturn(Optional.of(expired));

        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(raw);

        assertThatThrownBy(() -> authService.refreshTokens(req))
            .isInstanceOf(com.naturals.franchise.auth.exception.TokenExpiredException.class);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static User activeUser(String email) {
        User u = new User();
        u.setId(1L);
        u.setEmail(email);
        u.setStatus(UserStatus.ACTIVE);
        u.setFailedLoginAttempts(0);
        u.setMfaEnabled(false);
        u.setRoles(Set.of());
        return u;
    }

    private static LoginRequest loginRequest(String email, String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }
}
