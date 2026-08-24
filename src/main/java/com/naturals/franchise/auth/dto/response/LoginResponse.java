package com.naturals.franchise.auth.dto.response;

public class LoginResponse {

    // Set when MFA is enabled and TOTP verification is needed
    private boolean requiresMfa;
    // Set when the role mandates MFA but the user hasn't set it up yet
    private boolean requiresMfaSetup;
    // Short-lived pre-auth JWT; present when requiresMfa or requiresMfaSetup is true
    private String mfaToken;

    // Present when authentication is fully complete (no MFA step needed)
    private String accessToken;
    private String refreshToken;
    private long expiresIn;

    private LoginResponse() {}

    public static LoginResponse mfaPending(String mfaToken) {
        LoginResponse r = new LoginResponse();
        r.requiresMfa = true;
        r.mfaToken = mfaToken;
        return r;
    }

    public static LoginResponse mfaSetupRequired(String mfaToken) {
        LoginResponse r = new LoginResponse();
        r.requiresMfaSetup = true;
        r.mfaToken = mfaToken;
        return r;
    }

    public static LoginResponse authenticated(String accessToken, String refreshToken, long expiresIn) {
        LoginResponse r = new LoginResponse();
        r.accessToken = accessToken;
        r.refreshToken = refreshToken;
        r.expiresIn = expiresIn;
        return r;
    }

    public boolean isRequiresMfa() { return requiresMfa; }
    public boolean isRequiresMfaSetup() { return requiresMfaSetup; }
    public String getMfaToken() { return mfaToken; }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public long getExpiresIn() { return expiresIn; }
}
