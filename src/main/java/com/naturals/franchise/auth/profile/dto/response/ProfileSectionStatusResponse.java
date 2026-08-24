package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;

import java.time.LocalDateTime;

public class ProfileSectionStatusResponse {

    private ProfileSection sectionName;
    private SectionStatus status;
    private String rejectionReason;
    private LocalDateTime updatedAt;

    private Long updatedBy;

    public static ProfileSectionStatusResponse from(ProfileSectionStatus s) {
        ProfileSectionStatusResponse r = new ProfileSectionStatusResponse();
        r.sectionName = s.getSectionName();
        r.status = s.getStatus();
        r.rejectionReason = s.getRejectionReason();
        r.updatedAt = s.getUpdatedAt();
        r.updatedBy = s.getUpdatedBy();
        return r;
    }

    public ProfileSection getSectionName() { return sectionName; }
    public void setSectionName(ProfileSection sectionName) { this.sectionName = sectionName; }

    public SectionStatus getStatus() { return status; }
    public void setStatus(SectionStatus status) { this.status = status; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
