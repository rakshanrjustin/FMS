package com.naturals.franchise.auth.profile.dto.request;

import jakarta.validation.constraints.NotBlank;

public class SectionRejectRequest {

    @NotBlank(message = "rejectionReason is required")
    private String rejectionReason;

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
}
