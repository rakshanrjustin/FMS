package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.enums.ProfileSection;

public interface NotificationDispatchService {
    void notifyFranchiseeSubmitted(Long franchiseeId);
    void notifySectionVerified(Long franchiseeId, ProfileSection section);
    void notifySectionRejected(Long franchiseeId, ProfileSection section, String reason);
    void notifyOnboarded(Long franchiseeId);
}
