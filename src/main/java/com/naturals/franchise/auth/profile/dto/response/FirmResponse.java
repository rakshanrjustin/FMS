package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.enums.FirmType;

import java.time.LocalDateTime;
import java.util.List;

public class FirmResponse {

    private Long id;
    private Long franchiseeId;
    private String name;
    private FirmType firmType;
    private String gstNumber;
    private String panNumber;
    private String bankAccountNumber;
    private String bankIfsc;
    private String bankAccountHolder;
    private String bankName;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<SalonResponse> salons;

    public static FirmResponse from(Firm f) {
        FirmResponse r = new FirmResponse();
        r.id = f.getId();
        r.franchiseeId = f.getFranchiseeId();
        r.name = f.getName();
        r.firmType = f.getFirmType();
        r.gstNumber = f.getGstNumber();
        r.panNumber = f.getPanNumber();
        r.bankAccountNumber = f.getBankAccountNumber();
        r.bankIfsc = f.getBankIfsc();
        r.bankAccountHolder = f.getBankAccountHolder();
        r.bankName = f.getBankName();
        r.addressLine1 = f.getAddressLine1();
        r.addressLine2 = f.getAddressLine2();
        r.city = f.getCity();
        r.state = f.getState();
        r.pincode = f.getPincode();
        r.country = f.getCountry();
        r.createdAt = f.getCreatedAt();
        r.updatedAt = f.getUpdatedAt();
        return r;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFranchiseeId() { return franchiseeId; }
    public void setFranchiseeId(Long franchiseeId) { this.franchiseeId = franchiseeId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public FirmType getFirmType() { return firmType; }
    public void setFirmType(FirmType firmType) { this.firmType = firmType; }

    public String getGstNumber() { return gstNumber; }
    public void setGstNumber(String gstNumber) { this.gstNumber = gstNumber; }

    public String getPanNumber() { return panNumber; }
    public void setPanNumber(String panNumber) { this.panNumber = panNumber; }

    public String getBankAccountNumber() { return bankAccountNumber; }
    public void setBankAccountNumber(String bankAccountNumber) { this.bankAccountNumber = bankAccountNumber; }

    public String getBankIfsc() { return bankIfsc; }
    public void setBankIfsc(String bankIfsc) { this.bankIfsc = bankIfsc; }

    public String getBankAccountHolder() { return bankAccountHolder; }
    public void setBankAccountHolder(String bankAccountHolder) { this.bankAccountHolder = bankAccountHolder; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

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

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<SalonResponse> getSalons() { return salons; }
    public void setSalons(List<SalonResponse> salons) { this.salons = salons; }
}
