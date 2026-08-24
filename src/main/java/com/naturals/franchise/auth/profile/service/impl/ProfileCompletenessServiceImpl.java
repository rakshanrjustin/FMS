package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.response.CompletenessResponse;
import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.enums.FranchiseeType;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRelationRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.ProfileCompletenessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class ProfileCompletenessServiceImpl implements ProfileCompletenessService {

    private final FranchiseeRepository franchiseeRepo;
    private final FranchiseeRelationRepository relationRepo;
    private final FirmRepository firmRepo;
    private final SalonRepository salonRepo;
    private final ProfileSectionStatusRepository sectionRepo;

    public ProfileCompletenessServiceImpl(FranchiseeRepository franchiseeRepo,
                                          FranchiseeRelationRepository relationRepo,
                                          FirmRepository firmRepo,
                                          SalonRepository salonRepo,
                                          ProfileSectionStatusRepository sectionRepo) {
        this.franchiseeRepo = franchiseeRepo;
        this.relationRepo = relationRepo;
        this.firmRepo = firmRepo;
        this.salonRepo = salonRepo;
        this.sectionRepo = sectionRepo;
    }

    @Override
    public CompletenessResponse getCompleteness(Long franchiseeId) {
        Franchisee franchisee = franchiseeRepo.findById(franchiseeId)
                .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));

        List<String> missing = new ArrayList<>();
        int completedSections = 0;

        completedSections += checkFranchiseeInfo(franchisee, missing);
        completedSections += checkRelations(franchisee, missing);
        completedSections += checkFirms(franchiseeId, missing);
        completedSections += checkSalons(franchiseeId, missing);

        int complianceCompleteness = completedSections * 25;

        List<FranchiseeRelation> relations = relationRepo.findByFranchiseeId(franchiseeId);
        int richCount = 0;
        for (FranchiseeRelation r : relations) {
            if (r.getDateOfBirth() != null || r.getAnniversaryDate() != null) richCount++;
        }
        int relationshipRichness = relations.isEmpty() ? 0 : (richCount * 100 / relations.size());

        return new CompletenessResponse(complianceCompleteness, relationshipRichness, missing);
    }

    private int checkFranchiseeInfo(Franchisee franchisee, List<String> missing) {
        Optional<ProfileSectionStatus> ss = sectionRepo.findByFranchiseeIdAndSectionName(
                franchisee.getId(), ProfileSection.FRANCHISEE_INFO);
        if (ss.isPresent() && ss.get().getStatus() == SectionStatus.VERIFIED) return 1;

        boolean complete = true;
        if (blank(franchisee.getPanNumber())) { missing.add("Franchisee PAN number"); complete = false; }
        if (blank(franchisee.getAddressLine1())) { missing.add("Franchisee Address Line 1"); complete = false; }
        if (blank(franchisee.getCity())) { missing.add("Franchisee City"); complete = false; }
        if (blank(franchisee.getState())) { missing.add("Franchisee State"); complete = false; }
        if (blank(franchisee.getPincode())) { missing.add("Franchisee Pincode"); complete = false; }
        if (franchisee.getFranchiseeType() == FranchiseeType.INDIVIDUAL
                && franchisee.getDateOfBirth() == null) {
            missing.add("Date of birth (required for Individual)");
            complete = false;
        }
        if (franchisee.getFranchiseeType() == FranchiseeType.COMPANY
                && blank(franchisee.getCompanyRegistrationNumber())) {
            missing.add("Company registration number");
            complete = false;
        }
        return complete ? 1 : 0;
    }

    private int checkRelations(Franchisee franchisee, List<String> missing) {
        Optional<ProfileSectionStatus> ss = sectionRepo.findByFranchiseeIdAndSectionName(
                franchisee.getId(), ProfileSection.RELATIONS);
        if (ss.isPresent() && ss.get().getStatus() == SectionStatus.VERIFIED) return 1;

        long relCount = relationRepo.countByFranchiseeId(franchisee.getId());
        boolean complete = true;
        if (relCount == 0) { missing.add("At least one relation entry required"); complete = false; }
        if (!franchisee.isRelationsConsentGiven()) { missing.add("Relations consent must be given"); complete = false; }
        return complete ? 1 : 0;
    }

    private int checkFirms(Long franchiseeId, List<String> missing) {
        Optional<ProfileSectionStatus> ss = sectionRepo.findByFranchiseeIdAndSectionName(
                franchiseeId, ProfileSection.FIRMS);
        if (ss.isPresent() && ss.get().getStatus() == SectionStatus.VERIFIED) return 1;

        List<Firm> firms = firmRepo.findByFranchiseeId(franchiseeId);
        if (firms.isEmpty()) { missing.add("At least one firm required"); return 0; }

        boolean complete = true;
        for (Firm f : firms) {
            if (blank(f.getGstNumber())) { missing.add("GST number (Firm: " + f.getName() + ")"); complete = false; }
            if (blank(f.getPanNumber())) { missing.add("PAN number (Firm: " + f.getName() + ")"); complete = false; }
            if (blank(f.getBankAccountNumber())) { missing.add("Bank account number (Firm: " + f.getName() + ")"); complete = false; }
            if (blank(f.getBankIfsc())) { missing.add("Bank IFSC (Firm: " + f.getName() + ")"); complete = false; }
        }
        return complete ? 1 : 0;
    }

    private int checkSalons(Long franchiseeId, List<String> missing) {
        Optional<ProfileSectionStatus> ss = sectionRepo.findByFranchiseeIdAndSectionName(
                franchiseeId, ProfileSection.SALONS);
        if (ss.isPresent() && ss.get().getStatus() == SectionStatus.VERIFIED) return 1;

        List<Salon> salons = salonRepo.findCurrentSalonsByFranchiseeId(franchiseeId);
        if (salons.isEmpty()) { missing.add("At least one salon required"); return 0; }

        boolean complete = true;
        for (Salon s : salons) {
            if (blank(s.getAddressLine1())) { missing.add("Address Line 1 (Salon: " + s.getName() + ")"); complete = false; }
            if (blank(s.getCity())) { missing.add("City (Salon: " + s.getName() + ")"); complete = false; }
            if (blank(s.getState())) { missing.add("State (Salon: " + s.getName() + ")"); complete = false; }
            if (blank(s.getPincode())) { missing.add("Pincode (Salon: " + s.getName() + ")"); complete = false; }
            if (s.getAreaSqft() == null) { missing.add("Area sqft (Salon: " + s.getName() + ")"); complete = false; }
            if (s.getInaugurationDate() == null) { missing.add("Inauguration date (Salon: " + s.getName() + ")"); complete = false; }
        }
        return complete ? 1 : 0;
    }

    private boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
