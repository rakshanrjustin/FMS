package com.naturals.franchise.auth.profile.entity;

import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "profile_section_status_history")
public class ProfileSectionStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "franchisee_id", nullable = false)
    private Long franchiseeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "section_name", nullable = false, length = 30)
    private ProfileSection sectionName;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", nullable = false, length = 20)
    private SectionStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private SectionStatus newStatus;

    @Column(name = "changed_by", nullable = false)
    private Long changedBy;

    @Column(name = "reason", length = 1000)
    private String reason;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @PrePersist
    void onCreate() {
        changedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    // ── Getters and setters ──────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFranchiseeId() { return franchiseeId; }
    public void setFranchiseeId(Long franchiseeId) { this.franchiseeId = franchiseeId; }

    public ProfileSection getSectionName() { return sectionName; }
    public void setSectionName(ProfileSection sectionName) { this.sectionName = sectionName; }

    public SectionStatus getOldStatus() { return oldStatus; }
    public void setOldStatus(SectionStatus oldStatus) { this.oldStatus = oldStatus; }

    public SectionStatus getNewStatus() { return newStatus; }
    public void setNewStatus(SectionStatus newStatus) { this.newStatus = newStatus; }

    public Long getChangedBy() { return changedBy; }
    public void setChangedBy(Long changedBy) { this.changedBy = changedBy; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}
