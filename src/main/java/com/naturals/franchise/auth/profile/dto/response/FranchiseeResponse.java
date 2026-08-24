package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.enums.FranchiseeStatus;
import com.naturals.franchise.auth.profile.enums.FranchiseeType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class FranchiseeResponse {

    private Long id;
    private Long userId;
    private FranchiseeType franchiseeType;
    private String panNumber;
    private LocalDate dateOfBirth;
    private String companyRegistrationNumber;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private boolean relationsConsentGiven;
    private FranchiseeStatus overallStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ProfileSectionStatusResponse> sections;
    private List<FranchiseeRelationResponse> relations;
    private List<FirmResponse> firms;

    public static FranchiseeResponse from(Franchisee f) {
        FranchiseeResponse r = new FranchiseeResponse();
        r.id = f.getId();
        r.userId = f.getUserId();
        r.franchiseeType = f.getFranchiseeType();
        r.panNumber = f.getPanNumber();
        r.dateOfBirth = f.getDateOfBirth();
        r.companyRegistrationNumber = f.getCompanyRegistrationNumber();
        r.addressLine1 = f.getAddressLine1();
        r.addressLine2 = f.getAddressLine2();
        r.city = f.getCity();
        r.state = f.getState();
        r.pincode = f.getPincode();
        r.country = f.getCountry();
        r.relationsConsentGiven = f.isRelationsConsentGiven();
        r.overallStatus = f.getOverallStatus();
        r.createdAt = f.getCreatedAt();
        r.updatedAt = f.getUpdatedAt();
        return r;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public FranchiseeType getFranchiseeType() { return franchiseeType; }
    public void setFranchiseeType(FranchiseeType franchiseeType) { this.franchiseeType = franchiseeType; }

    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }

    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    public String getCompanyRegistrationNumber() { return companyRegistrationNumber; }
    public void setCompanyRegistrationNumber(String v) { this.companyRegistrationNumber = v; }

    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String addressLine1) { this.addressLine1 = addressLine1; }

    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String addressLine2) { this.addressLine2 = addressLine2; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getPincode() { return pincode; }
    public void setPincode(String pincode) { this.pincode = pincode; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public boolean isRelationsConsentGiven() { return relationsConsentGiven; }
    public void setRelationsConsentGiven(boolean v) { this.relationsConsentGiven = v; }

    public FranchiseeStatus getOverallStatus() { return overallStatus; }
    public void setOverallStatus(FranchiseeStatus overallStatus) { this.overallStatus = overallStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<ProfileSectionStatusResponse> getSections() { return sections; }
    public void setSections(List<ProfileSectionStatusResponse> sections) { this.sections = sections; }

    public List<FranchiseeRelationResponse> getRelations() { return relations; }
    public void setRelations(List<FranchiseeRelationResponse> relations) { this.relations = relations; }

    public List<FirmResponse> getFirms() { return firms; }
    public void setFirms(List<FirmResponse> firms) { this.firms = firms; }
}
