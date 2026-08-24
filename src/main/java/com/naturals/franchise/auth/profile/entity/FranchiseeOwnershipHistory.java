package com.naturals.franchise.auth.profile.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "franchisee_ownership_history")
public class FranchiseeOwnershipHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "firm_id", nullable = false)
    private Long firmId;

    @Column(name = "old_franchisee_id", nullable = false)
    private Long oldFranchiseeId;

    @Column(name = "new_franchisee_id", nullable = false)
    private Long newFranchiseeId;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "supporting_document_ref", length = 500)
    private String supportingDocumentRef;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    // ── Getters and setters ──────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFirmId() { return firmId; }
    public void setFirmId(Long firmId) { this.firmId = firmId; }

    public Long getOldFranchiseeId() { return oldFranchiseeId; }
    public void setOldFranchiseeId(Long oldFranchiseeId) { this.oldFranchiseeId = oldFranchiseeId; }

    public Long getNewFranchiseeId() { return newFranchiseeId; }
    public void setNewFranchiseeId(Long newFranchiseeId) { this.newFranchiseeId = newFranchiseeId; }

    public LocalDate getTransferDate() { return transferDate; }
    public void setTransferDate(LocalDate transferDate) { this.transferDate = transferDate; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Long getApprovedBy() { return approvedBy; }
    public void setApprovedBy(Long approvedBy) { this.approvedBy = approvedBy; }

    public String getSupportingDocumentRef() { return supportingDocumentRef; }
    public void setSupportingDocumentRef(String supportingDocumentRef) {
        this.supportingDocumentRef = supportingDocumentRef;
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
