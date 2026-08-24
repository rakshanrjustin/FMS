package com.naturals.franchise.auth.service;

public interface TotpService {

    String generateSecret();

    String generateQrCodeUri(String base32Secret, String email, String issuer);

    boolean verifyTotp(String base32Secret, String totp);
}
