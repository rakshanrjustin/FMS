package com.naturals.franchise.auth.service;

public interface AuditService {

    void recordLoginAttempt(Long userId, String emailAttempted, boolean success,
                            String failureReason, String ipAddress, String userAgent);
}
