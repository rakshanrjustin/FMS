package com.naturals.franchise.auth.service.impl;

import com.naturals.franchise.auth.entity.LoginAuditLog;
import com.naturals.franchise.auth.repository.LoginAuditLogRepository;
import com.naturals.franchise.auth.service.AuditService;
import org.springframework.stereotype.Service;

@Service
public class AuditServiceImpl implements AuditService {

    private final LoginAuditLogRepository repository;

    public AuditServiceImpl(LoginAuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    public void recordLoginAttempt(Long userId, String emailAttempted, boolean success,
                                   String failureReason, String ipAddress, String userAgent) {
        LoginAuditLog log = new LoginAuditLog();
        log.setUserId(userId);
        log.setEmailAttempted(emailAttempted);
        log.setSuccess(success);
        log.setFailureReason(failureReason);
        log.setIpAddress(ipAddress != null ? ipAddress : "unknown");
        log.setUserAgent(userAgent != null
            ? userAgent.substring(0, Math.min(userAgent.length(), 500))
            : null);
        repository.save(log);
    }
}
