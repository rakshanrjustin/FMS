package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.dto.request.ActivateRequest;
import com.naturals.franchise.auth.dto.request.ForgotPasswordRequest;
import com.naturals.franchise.auth.dto.request.LoginRequest;
import com.naturals.franchise.auth.dto.request.MfaEnableRequest;
import com.naturals.franchise.auth.dto.request.MfaVerifyRequest;
import com.naturals.franchise.auth.dto.request.RefreshRequest;
import com.naturals.franchise.auth.dto.request.ResetPasswordRequest;
import com.naturals.franchise.auth.dto.response.LoginResponse;
import com.naturals.franchise.auth.dto.response.MfaSetupResponse;
import com.naturals.franchise.auth.dto.response.TokenResponse;
import com.naturals.franchise.auth.entity.RefreshToken;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.entity.UserActionToken;
import com.naturals.franchise.auth.enums.TokenType;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.exception.AccountLockedException;
import com.naturals.franchise.auth.exception.InvalidCredentialsException;
import com.naturals.franchise.auth.exception.InvalidTokenException;
import com.naturals.franchise.auth.exception.TokenExpiredException;
import com.naturals.franchise.auth.repository.RefreshTokenRepository;
import com.naturals.franchise.auth.repository.UserActionTokenRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.security.JwtTokenProvider;
import com.naturals.franchise.auth.service.AuditService;
import com.naturals.franchise.auth.service.AuthService;
import com.naturals.franchise.auth.service.EmailService;
import com.naturals.franchise.auth.service.EncryptionService;
import com.naturals.franchise.auth.service.TotpService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserActionTokenRepository actionTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final TotpService totpService;
    private final EncryptionService encryptionService;
    private final AuditService auditService;
    private final EmailService emailService;
    private final TokenHelper tokenHelper;
    private final int maxFailedAttempts;
    private final int lockoutDurationMinutes;
    private final long refreshTokenTtlSeconds;
    private final String totpIssuer;

    public AuthServiceImpl(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            UserActionTokenRepository actionTokenRepository,
            JwtTokenProvider jwtTokenProvider,
            PasswordEncoder passwordEncoder,
            TotpService totpService,
            EncryptionService encryptionService,
            AuditService auditService,
            EmailService emailService,
            TokenHelper tokenHelper,
            @Value("${app.security.account-lockout.max-failed-attempts}") int maxFailedAttempts,
            @Value("${app.security.account-lockout.lockout-duration-minutes}") int lockoutDurationMinutes,
            @Value("${app.security.jwt.refresh-token-ttl-seconds}") long refreshTokenTtlSeconds,
            @Value("${app.security.mfa.totp-issuer}") String totpIssuer) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.actionTokenRepository = actionTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.totpService = totpService;
        this.encryptionService = encryptionService;
        this.auditService = auditService;
        this.emailService = emailService;
        this.tokenHelper = tokenHelper;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutDurationMinutes = lockoutDurationMinutes;
        this.refreshTokenTtlSeconds = refreshTokenTtlSeconds;
        this.totpIssuer = totpIssuer;
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request, String ipAddress, String userAgent) {
        String email = request.getEmail().toLowerCase().strip();

        // Look up user — a missing email is audited but gets the same API response
        // as a wrong password so the caller cannot enumerate valid addresses.
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            auditService.recordLoginAttempt(null, email, false, "USER_NOT_FOUND", ipAddress, userAgent);
            throw new InvalidCredentialsException();
        }

        // Account lockout check
        if (user.isCurrentlyLocked()) {
            auditService.recordLoginAttempt(user.getId(), email, false, "ACCOUNT_LOCKED", ipAddress, userAgent);
            throw new AccountLockedException();
        }

        // Inactive account (DISABLED or PENDING_ACTIVATION with no password)
        if (user.getStatus() == UserStatus.DISABLED) {
            auditService.recordLoginAttempt(user.getId(), email, false, "ACCOUNT_DISABLED", ipAddress, userAgent);
            throw new InvalidCredentialsException();
        }
        if (user.getStatus() == UserStatus.PENDING_ACTIVATION || user.getPasswordHash() == null) {
            auditService.recordLoginAttempt(user.getId(), email, false, "NOT_ACTIVATED", ipAddress, userAgent);
            throw new InvalidCredentialsException();
        }

        // Password check
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(lockoutDurationMinutes));
            }
            userRepository.save(user);
            auditService.recordLoginAttempt(user.getId(), email, false, "INVALID_CREDENTIALS", ipAddress, userAgent);
            throw new InvalidCredentialsException();
        }

        // Password correct — reset lockout counters
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        // Determine MFA state and issue appropriate response
        if (user.isMfaEnabled()) {
            auditService.recordLoginAttempt(user.getId(), email, true, "MFA_REQUIRED", ipAddress, userAgent);
            String mfaToken = jwtTokenProvider.generateMfaPendingToken(user.getId(), email);
            return LoginResponse.mfaPending(mfaToken);
        }

        if (user.requiresMfa()) {
            // Role mandates MFA but it hasn't been set up yet — issue setup token
            auditService.recordLoginAttempt(user.getId(), email, true, "MFA_SETUP_REQUIRED", ipAddress, userAgent);
            String mfaToken = jwtTokenProvider.generateMfaSetupRequiredToken(user.getId(), email);
            return LoginResponse.mfaSetupRequired(mfaToken);
        }

        // Fully authenticated
        auditService.recordLoginAttempt(user.getId(), email, true, null, ipAddress, userAgent);
        return LoginResponse.authenticated(
            generateAccessToken(user),
            createAndSaveRefreshToken(user.getId(), UUID.randomUUID().toString()),
            jwtTokenProvider.getAccessTokenTtlSeconds()
        );
    }

    @Override
    @Transactional
    public TokenResponse verifyMfa(Long userId, MfaVerifyRequest request) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new InvalidTokenException("User not found"));

        if (!user.isMfaEnabled() || user.getMfaSecretEncrypted() == null) {
            throw new InvalidTokenException("MFA is not enabled for this account");
        }

        String plainSecret = encryptionService.decrypt(user.getMfaSecretEncrypted());
        if (!totpService.verifyTotp(plainSecret, request.getTotp())) {
            throw new InvalidCredentialsException();
        }

        return new TokenResponse(
            generateAccessToken(user),
            createAndSaveRefreshToken(user.getId(), UUID.randomUUID().toString()),
            jwtTokenProvider.getAccessTokenTtlSeconds()
        );
    }

    @Override
    @Transactional
    public TokenResponse refreshTokens(RefreshRequest request) {
        String hash = TokenHelper.sha256Hex(request.getRefreshToken());

        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new InvalidTokenException("Refresh token not recognised"));

        if (existing.isRevoked()) {
            // Token reuse detected — revoke the entire family to contain theft
            List<RefreshToken> activeInFamily =
                refreshTokenRepository.findByFamilyIdAndRevokedFalse(existing.getFamilyId());
            activeInFamily.forEach(t -> t.setRevoked(true));
            refreshTokenRepository.saveAll(activeInFamily);
            throw new InvalidTokenException("Refresh token already used; re-authentication required");
        }

        if (existing.isExpired()) {
            throw new TokenExpiredException("Refresh token has expired");
        }

        User user = userRepository.findById(existing.getUserId())
            .orElseThrow(() -> new InvalidTokenException("Associated user not found"));

        // Issue the new token in the same family
        String rawNew = TokenHelper.generateRaw();
        RefreshToken newToken = buildRefreshToken(user.getId(), rawNew, existing.getFamilyId());
        refreshTokenRepository.save(newToken);

        // Revoke the old token and link it to the new one
        existing.setRevoked(true);
        existing.setReplacedByTokenId(newToken.getId());
        refreshTokenRepository.save(existing);

        return new TokenResponse(
            generateAccessToken(user),
            rawNew,
            jwtTokenProvider.getAccessTokenTtlSeconds()
        );
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken, Long userId) {
        String hash = TokenHelper.sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (token.getUserId().equals(userId)) {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            }
        });
    }

    @Override
    @Transactional
    public void activate(ActivateRequest request) {
        String hash = TokenHelper.sha256Hex(request.getToken());

        UserActionToken actionToken = actionTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new InvalidTokenException("Activation token is invalid"));

        if (actionToken.getTokenType() != TokenType.ACTIVATION) {
            throw new InvalidTokenException("Token is not an activation token");
        }
        if (actionToken.isUsed()) {
            throw new InvalidTokenException("Activation token has already been used");
        }
        if (actionToken.isExpired()) {
            throw new TokenExpiredException("Activation token has expired");
        }

        User user = userRepository.findById(actionToken.getUserId())
            .orElseThrow(() -> new InvalidTokenException("User not found"));

        if (user.getStatus() != UserStatus.PENDING_ACTIVATION) {
            throw new InvalidTokenException("Account is not pending activation");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        actionToken.setUsed(true);
        actionTokenRepository.save(actionToken);
    }

    @Override
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().toLowerCase().strip();
        // Generic response regardless of whether the email exists — prevents enumeration
        userRepository.findByEmail(email).ifPresent(user -> {
            if (user.getStatus() == UserStatus.ACTIVE) {
                String rawToken = tokenHelper.createActionToken(user.getId(), TokenType.PASSWORD_RESET);
                emailService.sendPasswordResetToken(user.getEmail(), user.getFullName(), rawToken);
            }
        });
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String hash = TokenHelper.sha256Hex(request.getToken());

        UserActionToken actionToken = actionTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> new InvalidTokenException("Password reset token is invalid"));

        if (actionToken.getTokenType() != TokenType.PASSWORD_RESET) {
            throw new InvalidTokenException("Token is not a password reset token");
        }
        if (actionToken.isUsed()) {
            throw new InvalidTokenException("Password reset token has already been used");
        }
        if (actionToken.isExpired()) {
            throw new TokenExpiredException("Password reset token has expired");
        }

        User user = userRepository.findById(actionToken.getUserId())
            .orElseThrow(() -> new InvalidTokenException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        actionToken.setUsed(true);
        actionTokenRepository.save(actionToken);

        // Invalidate all active refresh tokens — password change must end all sessions
        List<RefreshToken> active = refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId());
        active.forEach(t -> t.setRevoked(true));
        refreshTokenRepository.saveAll(active);
    }

    @Override
    public MfaSetupResponse getMfaSetup(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new InvalidTokenException("User not found"));
        String secret = totpService.generateSecret();
        String qrUri = totpService.generateQrCodeUri(secret, user.getEmail(), totpIssuer);
        return new MfaSetupResponse(secret, qrUri);
    }

    @Override
    @Transactional
    public TokenResponse enableMfa(Long userId, MfaEnableRequest request, boolean issueTokensAfterEnable) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new InvalidTokenException("User not found"));

        if (!totpService.verifyTotp(request.getSecret(), request.getTotp())) {
            throw new InvalidCredentialsException();
        }

        String encrypted = encryptionService.encrypt(request.getSecret());
        user.setMfaSecretEncrypted(encrypted);
        user.setMfaEnabled(true);
        userRepository.save(user);

        if (issueTokensAfterEnable) {
            return new TokenResponse(
                generateAccessToken(user),
                createAndSaveRefreshToken(user.getId(), UUID.randomUUID().toString()),
                jwtTokenProvider.getAccessTokenTtlSeconds()
            );
        }
        return null;
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private String generateAccessToken(User user) {
        List<String> roles = user.getRoles().stream()
            .map(r -> r.getName())
            .collect(Collectors.toList());
        return jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roles);
    }

    private String createAndSaveRefreshToken(Long userId, String familyId) {
        String raw = TokenHelper.generateRaw();
        RefreshToken token = buildRefreshToken(userId, raw, familyId);
        refreshTokenRepository.save(token);
        return raw;
    }

    private RefreshToken buildRefreshToken(Long userId, String rawToken, String familyId) {
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setTokenHash(TokenHelper.sha256Hex(rawToken));
        token.setFamilyId(familyId);
        token.setRevoked(false);
        token.setExpiresAt(LocalDateTime.now(ZoneOffset.UTC)
            .plusSeconds(refreshTokenTtlSeconds));
        return token;
    }
}
