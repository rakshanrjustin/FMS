package com.naturals.franchise.auth.service;

public interface EmailService {

    void sendActivationToken(String toEmail, String fullName, String rawToken);

    void sendPasswordResetToken(String toEmail, String fullName, String rawToken);
}
