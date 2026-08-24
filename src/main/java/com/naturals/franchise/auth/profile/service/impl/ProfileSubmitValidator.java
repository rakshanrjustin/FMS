package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.enums.FranchiseeType;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.ProfileValidationException;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRelationRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ProfileSubmitValidator {

    private final FranchiseeRelationRepository relationRepo;
    private final FirmRepository firmRepo;
    private final SalonRepository salonRepo;
    private final ProfileSectionStatusRepository sectionRepo;

    public ProfileSubmitValidator(FranchiseeRelationRepository relationRepo,
                                  FirmRepository firmRepo,
                                  SalonRepository salonRepo,
                                  ProfileSectionStatusRepository sectionRepo) {
        this.relationRepo = relationRepo;
        this.firmRepo = firmRepo;
        this.salonRepo = salonRepo;
        this.sectionRepo = sectionRepo;
    }

    public void validate(Franchisee franchisee) {
        List<String> errors = new ArrayList<>();

        List<ProfileSectionStatus> statuses = sectionRepo.findByFranchiseeId(franchisee.getId());
        boolean anySubmitted = statuses.stream()
                .anyMatch(s -> s.getStatus() == SectionStatus.SUBMITTED);
        if (anySubmitted) {
            errors.add("One or more sections are already under review. Wait for admin action before resubmitting.");
        }

        // FRANCHISEE_INFO mandatory fields
        if (blank(franchisee.getPanNumber())) errors.add("PAN number is required");
        if (blank(franchisee.getAddressLine1())) errors.add("Address Line 1 is required");
        if (blank(franchisee.getCity())) errors.add("City is required");
        if (blank(franchisee.getState())) errors.add("State is required");
        if (blank(franchisee.getPincode())) errors.add("Pincode is required");
        if (franchisee.getFranchiseeType() == FranchiseeType.INDIVIDUAL
                && franchisee.getDateOfBirth() == null) {
            errors.add("Date of birth is required for Individual franchisees");
        }
        if (franchisee.getFranchiseeType() == FranchiseeType.COMPANY
                && blank(franchisee.getCompanyRegistrationNumber())) {
            errors.add("Company registration number is required for Company franchisees");
        }

        // RELATIONS
        long relCount = relationRepo.countByFranchiseeId(franchisee.getId());
        if (relCount == 0) errors.add("At least one relation entry is required");
        if (!franchisee.isRelationsConsentGiven()) errors.add("Consent for relations data must be given");

        // FIRMS
        List<Firm> firms = firmRepo.findByFranchiseeId(franchisee.getId());
        if (firms.isEmpty()) {
            errors.add("At least one firm is required");
        } else {
            for (Firm f : firms) {
                if (blank(f.getGstNumber())) errors.add("GST number is required for firm: " + f.getName());
                if (blank(f.getPanNumber())) errors.add("PAN number is required for firm: " + f.getName());
                if (blank(f.getBankAccountNumber())) errors.add("Bank account number is required for firm: " + f.getName());
                if (blank(f.getBankIfsc())) errors.add("Bank IFSC is required for firm: " + f.getName());
            }
        }

        // SALONS
        List<Salon> salons = salonRepo.findCurrentSalonsByFranchiseeId(franchisee.getId());
        if (salons.isEmpty()) {
            errors.add("At least one salon is required");
        } else {
            for (Salon s : salons) {
                if (blank(s.getAddressLine1())) errors.add("Address Line 1 is required for salon: " + s.getName());
                if (blank(s.getCity())) errors.add("City is required for salon: " + s.getName());
                if (blank(s.getState())) errors.add("State is required for salon: " + s.getName());
                if (blank(s.getPincode())) errors.add("Pincode is required for salon: " + s.getName());
                if (s.getAreaSqft() == null) errors.add("Area (sqft) is required for salon: " + s.getName());
                if (s.getInaugurationDate() == null) errors.add("Inauguration date is required for salon: " + s.getName());
            }
        }

        if (!errors.isEmpty()) {
            throw new ProfileValidationException(errors);
        }
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
