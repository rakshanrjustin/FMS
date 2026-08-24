package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.service.NotificationDispatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LoggingNotificationDispatchServiceImpl implements NotificationDispatchService {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationDispatchServiceImpl.class);

    @Override
    public void notifyFranchiseeSubmitted(Long franchiseeId) {
        log.warn("[NOTIFICATION STUB] Franchisee {} submitted profile for admin review", franchiseeId);
    }

    @Override
    public void notifySectionVerified(Long franchiseeId, ProfileSection section) {
        log.warn("[NOTIFICATION STUB] Section {} verified for franchisee {}", section, franchiseeId);
    }

    @Override
    public void notifySectionRejected(Long franchiseeId, ProfileSection section, String reason) {
        log.warn("[NOTIFICATION STUB] Section {} rejected for franchisee {} — reason: {}",
                section, franchiseeId, reason);
    }

    @Override
    public void notifyOnboarded(Long franchiseeId) {
        log.warn("[NOTIFICATION STUB] Franchisee {} has been fully ONBOARDED", franchiseeId);
    }
}
