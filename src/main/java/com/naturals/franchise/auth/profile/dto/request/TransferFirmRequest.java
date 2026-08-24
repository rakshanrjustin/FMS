package com.naturals.franchise.auth.profile.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class TransferFirmRequest {

    @NotNull(message = "newFirmId is required")
    private Long newFirmId;

    @NotNull(message = "transferDate is required")
    private LocalDate transferDate;

    private String reason;

    public Long getNewFirmId() { return newFirmId; }
    public void setNewFirmId(Long newFirmId) { this.newFirmId = newFirmId; }

    public LocalDate getTransferDate() { return transferDate; }
    public void setTransferDate(LocalDate transferDate) { this.transferDate = transferDate; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
