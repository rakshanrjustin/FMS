package com.naturals.franchise.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class MfaVerifyRequest {

    @NotBlank
    @Pattern(regexp = "\\d{6}", message = "TOTP code must be exactly 6 digits")
    private String totp;

    public String getTotp() { return totp; }
    public void setTotp(String totp) { this.totp = totp; }
}
