package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.ProfileSectionStatusHistory;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;

import java.time.LocalDateTime;

public class ProfileSectionStatusHistoryResponse {

    private Long id;
    private ProfileSection sectionName;
    private SectionStatus oldStatus;
    private SectionStatus newStatus;
    private Long changedBy;
    private String reason;
    private LocalDateTime changedAt;

    public static ProfileSectionStatusHistoryResponse from(ProfileSectionStatusHistory h) {
        ProfileSectionStatusHistoryResponse r = new ProfileSectionStatusHistoryResponse();
        r.id = h.getId();
        r.sectionName = h.getSectionName();
        r.oldStatus = h.getOldStatus();
        r.newStatus = h.getNewStatus();
        r.changedBy = h.getChangedBy();
        r.reason = h.getReason();
        r.changedAt = h.getChangedAt();
        return r;
    }

    public Long getId() { return id; }
    public ProfileSection getSectionName() { return sectionName; }
    public SectionStatus getOldStatus() { return oldStatus; }
    public SectionStatus getNewStatus() { return newStatus; }
    public Long getChangedBy() { return changedBy; }
    public String getReason() { return reason; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
