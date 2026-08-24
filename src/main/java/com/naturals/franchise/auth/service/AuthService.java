package com.naturals.franchise.auth.service;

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

public interface AuthService {

    LoginResponse login(LoginRequest request, String ipAddress, String userAgent);

    TokenResponse verifyMfa(Long userId, MfaVerifyRequest request);

    TokenResponse refreshTokens(RefreshRequest request);

    void logout(String rawRefreshToken, Long userId);

    void activate(ActivateRequest request);

    void forgotPassword(ForgotPasswordRequest request);

    void resetPassword(ResetPasswordRequest request);

    MfaSetupResponse getMfaSetup(Long userId);

    TokenResponse enableMfa(Long userId, MfaEnableRequest request, boolean issueTokensAfterEnable);
}
