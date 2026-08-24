package com.naturals.franchise.auth.profile.dto.request;

import com.naturals.franchise.auth.profile.enums.FranchiseeType;
import jakarta.validation.constraints.NotNull;

public class CreateFranchiseeRequest {

    @NotNull(message = "franchiseeType is required")
    private FranchiseeType franchiseeType;

    public FranchiseeType getFranchiseeType() { return franchiseeType; }
    public void setFranchiseeType(FranchiseeType franchiseeType) { this.franchiseeType = franchiseeType; }
}
