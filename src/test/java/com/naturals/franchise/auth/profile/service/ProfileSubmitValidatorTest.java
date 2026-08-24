package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.enums.FirmType;
import com.naturals.franchise.auth.profile.enums.FranchiseeType;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.ProfileValidationException;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRelationRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.impl.ProfileSubmitValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileSubmitValidatorTest {

    @Mock FranchiseeRelationRepository relationRepo;
    @Mock FirmRepository firmRepo;
    @Mock SalonRepository salonRepo;
    @Mock ProfileSectionStatusRepository sectionRepo;

    private ProfileSubmitValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ProfileSubmitValidator(relationRepo, firmRepo, salonRepo, sectionRepo);
    }

    // ── happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Valid INDIVIDUAL franchisee with all required data passes")
    void validate_validIndividual_passes() {
        Franchisee f = validIndividual();
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThatCode(() -> validator.validate(f)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Valid COMPANY franchisee with all required data passes")
    void validate_validCompany_passes() {
        Franchisee f = validCompany();
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThatCode(() -> validator.validate(f)).doesNotThrowAnyException();
    }

    // ── block if already SUBMITTED ────────────────────────────────────────────

    @Test
    @DisplayName("Blocks submission when a section is already SUBMITTED")
    void validate_sectionAlreadySubmitted_throws() {
        Franchisee f = validIndividual();
        ProfileSectionStatus submitted = sectionStatus(ProfileSection.FRANCHISEE_INFO, SectionStatus.SUBMITTED);
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of(submitted));
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThatThrownBy(() -> validator.validate(f))
                .isInstanceOf(ProfileValidationException.class)
                .satisfies(ex -> assertThat(((ProfileValidationException) ex).getErrors())
                        .anyMatch(e -> e.contains("already under review")));
    }

    // ── FRANCHISEE_INFO mandatory fields ─────────────────────────────────────

    @Test
    @DisplayName("Missing PAN number is rejected")
    void validate_missingPan_throws() {
        Franchisee f = validIndividual();
        f.setPanNumber(null);
        stubValidRelationsFirmsSalons();

        assertThrowsWithMessage(() -> validator.validate(f), "PAN");
    }

    @Test
    @DisplayName("Missing address line 1 is rejected")
    void validate_missingAddressLine1_throws() {
        Franchisee f = validIndividual();
        f.setAddressLine1(null);
        stubValidRelationsFirmsSalons();

        assertThrowsWithMessage(() -> validator.validate(f), "Address Line 1");
    }

    @Test
    @DisplayName("INDIVIDUAL without date of birth is rejected")
    void validate_individualMissingDob_throws() {
        Franchisee f = validIndividual();
        f.setDateOfBirth(null);
        stubValidRelationsFirmsSalons();

        assertThrowsWithMessage(() -> validator.validate(f), "date of birth");
    }

    @Test
    @DisplayName("COMPANY without company registration number is rejected")
    void validate_companyMissingRegNumber_throws() {
        Franchisee f = validCompany();
        f.setCompanyRegistrationNumber(null);
        stubValidRelationsFirmsSalons();

        assertThrowsWithMessage(() -> validator.validate(f), "Company registration");
    }

    // ── RELATIONS ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Empty relations list is rejected")
    void validate_emptyRelations_throws() {
        Franchisee f = validIndividual();
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(0L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThrowsWithMessage(() -> validator.validate(f), "relation");
    }

    @Test
    @DisplayName("Relations without consent is rejected")
    void validate_relationsWithoutConsent_throws() {
        Franchisee f = validIndividual();
        f.setRelationsConsentGiven(false);
        stubValidRelationsFirmsSalons();

        assertThrowsWithMessage(() -> validator.validate(f), "Consent");
    }

    // ── FIRMS ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("No firms is rejected")
    void validate_noFirms_throws() {
        Franchisee f = validIndividual();
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThrowsWithMessage(() -> validator.validate(f), "firm");
    }

    @Test
    @DisplayName("Firm missing GST number is rejected")
    void validate_firmMissingGst_throws() {
        Franchisee f = validIndividual();
        Firm firm = validFirm();
        firm.setGstNumber(null);
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(firm));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThrowsWithMessage(() -> validator.validate(f), "GST");
    }

    @Test
    @DisplayName("Firm missing bank account number is rejected")
    void validate_firmMissingBankAccount_throws() {
        Franchisee f = validIndividual();
        Firm firm = validFirm();
        firm.setBankAccountNumber(null);
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(firm));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));

        assertThrowsWithMessage(() -> validator.validate(f), "Bank account");
    }

    // ── SALONS ────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("No salons is rejected")
    void validate_noSalons_throws() {
        Franchisee f = validIndividual();
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of());

        assertThrowsWithMessage(() -> validator.validate(f), "salon");
    }

    @Test
    @DisplayName("Salon missing inauguration date is rejected")
    void validate_salonMissingInaugurationDate_throws() {
        Franchisee f = validIndividual();
        Salon salon = validSalon();
        salon.setInaugurationDate(null);
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(salon));

        assertThrowsWithMessage(() -> validator.validate(f), "Inauguration date");
    }

    @Test
    @DisplayName("Salon missing area (sqft) is rejected")
    void validate_salonMissingArea_throws() {
        Franchisee f = validIndividual();
        Salon salon = validSalon();
        salon.setAreaSqft(null);
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(salon));

        assertThrowsWithMessage(() -> validator.validate(f), "Area");
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Franchisee validIndividual() {
        Franchisee f = new Franchisee();
        f.setId(1L);
        f.setFranchiseeType(FranchiseeType.INDIVIDUAL);
        f.setPanNumber("ABCDE1234F");
        f.setDateOfBirth(LocalDate.of(1985, 6, 15));
        f.setAddressLine1("123 Main Street");
        f.setCity("Chennai");
        f.setState("Tamil Nadu");
        f.setPincode("600001");
        f.setRelationsConsentGiven(true);
        return f;
    }

    private Franchisee validCompany() {
        Franchisee f = new Franchisee();
        f.setId(1L);
        f.setFranchiseeType(FranchiseeType.COMPANY);
        f.setPanNumber("ABCDE1234F");
        f.setCompanyRegistrationNumber("U12345TN2020PTC123456");
        f.setAddressLine1("456 Corp Avenue");
        f.setCity("Chennai");
        f.setState("Tamil Nadu");
        f.setPincode("600002");
        f.setRelationsConsentGiven(true);
        return f;
    }

    private Firm validFirm() {
        Firm firm = new Firm();
        firm.setId(1L);
        firm.setName("Test Firm");
        firm.setFirmType(FirmType.PROPRIETORSHIP);
        firm.setGstNumber("22ABCDE1234F1ZA");
        firm.setPanNumber("ABCDE1234F");
        firm.setBankAccountNumber("123456789012");
        firm.setBankIfsc("SBIN0001234");
        return firm;
    }

    private Salon validSalon() {
        Salon salon = new Salon();
        salon.setId(1L);
        salon.setName("Test Salon");
        salon.setAddressLine1("789 Salon Road");
        salon.setCity("Chennai");
        salon.setState("Tamil Nadu");
        salon.setPincode("600003");
        salon.setAreaSqft(new BigDecimal("500.00"));
        salon.setInaugurationDate(LocalDate.of(2020, 6, 1));
        return salon;
    }

    private ProfileSectionStatus sectionStatus(ProfileSection section, SectionStatus status) {
        ProfileSectionStatus s = new ProfileSectionStatus();
        s.setFranchiseeId(1L);
        s.setSectionName(section);
        s.setStatus(status);
        return s;
    }

    private void stubValidRelationsFirmsSalons() {
        when(sectionRepo.findByFranchiseeId(1L)).thenReturn(List.of());
        when(relationRepo.countByFranchiseeId(1L)).thenReturn(1L);
        when(firmRepo.findByFranchiseeId(1L)).thenReturn(List.of(validFirm()));
        when(salonRepo.findCurrentSalonsByFranchiseeId(1L)).thenReturn(List.of(validSalon()));
    }

    private void assertThrowsWithMessage(Runnable action, String fragment) {
        assertThatThrownBy(action::run)
                .isInstanceOf(ProfileValidationException.class)
                .satisfies(ex -> assertThat(((ProfileValidationException) ex).getErrors())
                        .anyMatch(e -> e.toLowerCase().contains(fragment.toLowerCase())));
    }
}
