package com.naturals.franchise.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class MfaEnableRequest {

    // Base32-encoded secret returned from GET /mfa/setup
    @NotBlank
    private String secret;

    @NotBlank
    @Pattern(regexp = "\\d{6}", message = "TOTP code must be exactly 6 digits")
    private String totp;

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }

    public String getTotp() { return totp; }
    public void setTotp(String totp) { this.totp = totp; }
}
