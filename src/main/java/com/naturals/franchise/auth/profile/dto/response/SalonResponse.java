package com.naturals.franchise.auth.profile.dto.response;

import com.naturals.franchise.auth.profile.entity.Salon;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SalonResponse {

    private Long id;
    private String name;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String pincode;
    private String country;
    private BigDecimal areaSqft;
    private LocalDate inaugurationDate;
    private Long currentFirmId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SalonResponse from(Salon s) {
        SalonResponse r = new SalonResponse();
        r.id = s.getId();
        r.name = s.getName();
        r.addressLine1 = s.getAddressLine1();
        r.addressLine2 = s.getAddressLine2();
        r.city = s.getCity();
        r.state = s.getState();
        r.pincode = s.getPincode();
        r.country = s.getCountry();
        r.areaSqft = s.getAreaSqft();
        r.inaugurationDate = s.getInaugurationDate();
        r.createdAt = s.getCreatedAt();
        r.updatedAt = s.getUpdatedAt();
        return r;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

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

    public BigDecimal getAreaSqft() { return areaSqft; }
    public void setAreaSqft(BigDecimal areaSqft) { this.areaSqft = areaSqft; }

    public LocalDate getInaugurationDate() { return inaugurationDate; }
    public void setInaugurationDate(LocalDate inaugurationDate) { this.inaugurationDate = inaugurationDate; }

    public Long getCurrentFirmId() { return currentFirmId; }
    public void setCurrentFirmId(Long currentFirmId) { this.currentFirmId = currentFirmId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
