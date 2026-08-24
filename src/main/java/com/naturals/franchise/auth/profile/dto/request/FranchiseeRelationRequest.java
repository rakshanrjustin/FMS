package com.naturals.franchise.auth.profile.dto.request;

import com.naturals.franchise.auth.profile.enums.RelationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public class FranchiseeRelationRequest {

    @NotBlank(message = "name is required")
    private String name;

    @NotNull(message = "relationType is required")
    private RelationType relationType;

    private LocalDate dateOfBirth;
    private LocalDate anniversaryDate;
    private String phone;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public RelationType getRelationType() { return relationType; }
    public void setRelationType(RelationType relationType) { this.relationType = relationType; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public LocalDate getAnniversaryDate() { return anniversaryDate; }
    public void setAnniversaryDate(LocalDate anniversaryDate) { this.anniversaryDate = anniversaryDate; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
