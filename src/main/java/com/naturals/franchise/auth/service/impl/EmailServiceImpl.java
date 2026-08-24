package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Email delivery stub. The raw token is logged at WARN level so it is
 * visible in local dev/test without a real mail server.
 *
 * TODO: Replace with a real provider (SendGrid / AWS SES / SMTP) when
 *       email delivery is in scope. The EmailService interface is the only
 *       integration point — swap this implementation and add the provider's
 *       dependency to pom.xml.
 */
@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Override
    public void sendActivationToken(String toEmail, String fullName, String rawToken) {
        log.warn("[EMAIL STUB] Activation token for {} <{}>: {}", fullName, toEmail, rawToken);
    }

    @Override
    public void sendPasswordResetToken(String toEmail, String fullName, String rawToken) {
        log.warn("[EMAIL STUB] Password reset token for {} <{}>: {}", fullName, toEmail, rawToken);
    }
}
