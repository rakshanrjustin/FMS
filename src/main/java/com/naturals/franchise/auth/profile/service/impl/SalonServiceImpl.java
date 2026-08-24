package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.request.CreateSalonRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferFirmRequest;
import com.naturals.franchise.auth.profile.dto.response.SalonResponse;
import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.entity.SalonFirmHistory;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FirmNotFoundException;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.exception.ProfileAccessDeniedException;
import com.naturals.franchise.auth.profile.exception.SalonNotFoundException;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonFirmHistoryRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.SalonService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
@Transactional
public class SalonServiceImpl implements SalonService {

    private final SalonRepository salonRepo;
    private final FirmRepository firmRepo;
    private final FranchiseeRepository franchiseeRepo;
    private final SalonFirmHistoryRepository salonFirmHistoryRepo;
    private final ProfileSectionStatusRepository sectionRepo;

    public SalonServiceImpl(SalonRepository salonRepo,
                            FirmRepository firmRepo,
                            FranchiseeRepository franchiseeRepo,
                            SalonFirmHistoryRepository salonFirmHistoryRepo,
                            ProfileSectionStatusRepository sectionRepo) {
        this.salonRepo = salonRepo;
        this.firmRepo = firmRepo;
        this.franchiseeRepo = franchiseeRepo;
        this.salonFirmHistoryRepo = salonFirmHistoryRepo;
        this.sectionRepo = sectionRepo;
    }

    @Override
    public SalonResponse createSalon(Long firmId, CreateSalonRequest req, Long callerUserId) {
        Firm firm = requireFirm(firmId);
        assertFirmOwner(firm, callerUserId);

        Salon salon = new Salon();
        applySalonFields(salon, req);
        salon = salonRepo.save(salon);

        SalonFirmHistory history = new SalonFirmHistory();
        history.setSalonId(salon.getId());
        history.setFirmId(firmId);
        history.setStartDate(LocalDate.now(ZoneOffset.UTC));
        salonFirmHistoryRepo.save(history);

        resetSectionToDraftIfRejected(firm.getFranchiseeId(), ProfileSection.SALONS);

        SalonResponse r = SalonResponse.from(salon);
        r.setCurrentFirmId(firmId);
        return r;
    }

    @Override
    public SalonResponse updateSalon(Long salonId, CreateSalonRequest req, Long callerUserId) {
        Salon salon = requireSalon(salonId);
        SalonFirmHistory current = requireCurrentHistory(salonId);
        Firm firm = requireFirm(current.getFirmId());
        assertFirmOwner(firm, callerUserId);

        applySalonFields(salon, req);
        salon = salonRepo.save(salon);

        resetSectionToDraftIfRejected(firm.getFranchiseeId(), ProfileSection.SALONS);

        SalonResponse r = SalonResponse.from(salon);
        r.setCurrentFirmId(firm.getId());
        return r;
    }

    @Override
    public SalonResponse transferFirm(Long salonId, TransferFirmRequest req, Long callerUserId) {
        Salon salon = requireSalon(salonId);
        SalonFirmHistory current = requireCurrentHistory(salonId);
        Firm currentFirm = requireFirm(current.getFirmId());
        assertFirmOwner(currentFirm, callerUserId);

        Firm newFirm = requireFirm(req.getNewFirmId());
        assertFirmOwner(newFirm, callerUserId);

        // Close current assignment on the day before transfer date
        current.setEndDate(req.getTransferDate().minusDays(1));
        salonFirmHistoryRepo.save(current);

        // Open new assignment
        SalonFirmHistory newHistory = new SalonFirmHistory();
        newHistory.setSalonId(salonId);
        newHistory.setFirmId(req.getNewFirmId());
        newHistory.setStartDate(req.getTransferDate());
        newHistory.setReason(req.getReason());
        salonFirmHistoryRepo.save(newHistory);

        SalonResponse r = SalonResponse.from(salon);
        r.setCurrentFirmId(req.getNewFirmId());
        return r;
    }

    private void applySalonFields(Salon salon, CreateSalonRequest req) {
        if (req.getName() != null) salon.setName(req.getName());
        if (req.getAddressLine1() != null) salon.setAddressLine1(req.getAddressLine1());
        if (req.getAddressLine2() != null) salon.setAddressLine2(req.getAddressLine2());
        if (req.getCity() != null) salon.setCity(req.getCity());
        if (req.getState() != null) salon.setState(req.getState());
        if (req.getPincode() != null) salon.setPincode(req.getPincode());
        if (req.getCountry() != null) salon.setCountry(req.getCountry());
        if (req.getAreaSqft() != null) salon.setAreaSqft(req.getAreaSqft());
        if (req.getInaugurationDate() != null) salon.setInaugurationDate(req.getInaugurationDate());
    }

    private Salon requireSalon(Long salonId) {
        return salonRepo.findById(salonId)
                .orElseThrow(() -> new SalonNotFoundException(salonId));
    }

    private Firm requireFirm(Long firmId) {
        return firmRepo.findById(firmId)
                .orElseThrow(() -> new FirmNotFoundException(firmId));
    }

    private SalonFirmHistory requireCurrentHistory(Long salonId) {
        return salonFirmHistoryRepo.findBySalonIdAndEndDateIsNull(salonId)
                .orElseThrow(() -> new SalonNotFoundException(
                        "No active firm assignment found for salon " + salonId));
    }

    private void assertFirmOwner(Firm firm, Long callerUserId) {
        Franchisee franchisee = franchiseeRepo.findById(firm.getFranchiseeId())
                .orElseThrow(() -> new FranchiseeNotFoundException(firm.getFranchiseeId()));
        if (!franchisee.getUserId().equals(callerUserId)) {
            throw new ProfileAccessDeniedException("You do not have access to this salon");
        }
    }

    private void resetSectionToDraftIfRejected(Long franchiseeId, ProfileSection section) {
        sectionRepo.findByFranchiseeIdAndSectionName(franchiseeId, section)
                .filter(s -> s.getStatus() == SectionStatus.REJECTED)
                .ifPresent(s -> {
                    s.setStatus(SectionStatus.DRAFT);
                    s.setRejectionReason(null);
                    sectionRepo.save(s);
                });
    }
}
