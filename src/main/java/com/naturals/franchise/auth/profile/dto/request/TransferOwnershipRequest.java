package com.naturals.franchise.auth.profile.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class TransferOwnershipRequest {

    @NotNull(message = "newFranchiseeId is required")
    private Long newFranchiseeId;

    @NotNull(message = "transferDate is required")
    private LocalDate transferDate;

    @NotBlank(message = "reason is required")
    private String reason;

    private Long approvedBy;
    private String supportingDocumentRef;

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
}
