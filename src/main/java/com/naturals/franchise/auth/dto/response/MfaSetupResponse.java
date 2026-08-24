package com.naturals.franchise.auth.dto.response;

public class MfaSetupResponse {

    private String secret;
    private String qrCodeUri;

    public MfaSetupResponse(String secret, String qrCodeUri) {
        this.secret = secret;
        this.qrCodeUri = qrCodeUri;
    }

    public String getSecret() { return secret; }
    public String getQrCodeUri() { return qrCodeUri; }
}
