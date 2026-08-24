package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;
import com.naturals.franchise.auth.profile.enums.RelationType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class FranchiseeRelationResponse {

    private Long id;
    private Long franchiseeId;
    private String name;
    private RelationType relationType;
    private LocalDate dateOfBirth;
    private LocalDate anniversaryDate;
    private String phone;
    private LocalDateTime createdAt;

    public static FranchiseeRelationResponse from(FranchiseeRelation r) {
        FranchiseeRelationResponse dto = new FranchiseeRelationResponse();
        dto.id = r.getId();
        dto.franchiseeId = r.getFranchiseeId();
        dto.name = r.getName();
        dto.relationType = r.getRelationType();
        dto.dateOfBirth = r.getDateOfBirth();
        dto.anniversaryDate = r.getAnniversaryDate();
        dto.phone = r.getPhone();
        dto.createdAt = r.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFranchiseeId() { return franchiseeId; }
    public void setFranchiseeId(Long franchiseeId) { this.franchiseeId = franchiseeId; }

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

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
