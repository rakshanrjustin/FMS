package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.request.CreateFirmRequest;
import com.naturals.franchise.auth.profile.dto.request.TransferOwnershipRequest;
import com.naturals.franchise.auth.profile.dto.response.FirmResponse;
import com.naturals.franchise.auth.profile.dto.response.SalonResponse;
import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.FranchiseeOwnershipHistory;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FirmNotFoundException;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.exception.ProfileAccessDeniedException;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeOwnershipHistoryRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.FirmService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class FirmServiceImpl implements FirmService {

    private final FirmRepository firmRepo;
    private final FranchiseeRepository franchiseeRepo;
    private final FranchiseeOwnershipHistoryRepository ownershipHistoryRepo;
    private final SalonRepository salonRepo;
    private final ProfileSectionStatusRepository sectionRepo;

    public FirmServiceImpl(FirmRepository firmRepo,
                           FranchiseeRepository franchiseeRepo,
                           FranchiseeOwnershipHistoryRepository ownershipHistoryRepo,
                           SalonRepository salonRepo,
                           ProfileSectionStatusRepository sectionRepo) {
        this.firmRepo = firmRepo;
        this.franchiseeRepo = franchiseeRepo;
        this.ownershipHistoryRepo = ownershipHistoryRepo;
        this.salonRepo = salonRepo;
        this.sectionRepo = sectionRepo;
    }

    @Override
    public FirmResponse createFirm(Long franchiseeId, CreateFirmRequest req, Long callerUserId) {
        Franchisee franchisee = requireFranchisee(franchiseeId);
        assertFranchiseeOwner(franchisee, callerUserId);

        Firm firm = new Firm();
        firm.setFranchiseeId(franchiseeId);
        applyFirmFields(firm, req);
        firm = firmRepo.save(firm);

        resetSectionToDraftIfRejected(franchiseeId, ProfileSection.FIRMS);

        return buildFirmResponse(firm);
    }

    @Override
    public FirmResponse updateFirm(Long firmId, CreateFirmRequest req, Long callerUserId) {
        Firm firm = requireFirm(firmId);
        assertFirmOwner(firm, callerUserId);

        applyFirmFields(firm, req);
        firm = firmRepo.save(firm);

        resetSectionToDraftIfRejected(firm.getFranchiseeId(), ProfileSection.FIRMS);

        return buildFirmResponse(firm);
    }

    @Override
    public FirmResponse transferOwnership(Long firmId, TransferOwnershipRequest req, Long callerUserId) {
        Firm firm = requireFirm(firmId);
        assertFirmOwner(firm, callerUserId);

        if (!franchiseeRepo.existsById(req.getNewFranchiseeId())) {
            throw new FranchiseeNotFoundException(req.getNewFranchiseeId());
        }

        FranchiseeOwnershipHistory history = new FranchiseeOwnershipHistory();
        history.setFirmId(firmId);
        history.setOldFranchiseeId(firm.getFranchiseeId());
        history.setNewFranchiseeId(req.getNewFranchiseeId());
        history.setTransferDate(req.getTransferDate());
        history.setReason(req.getReason());
        history.setApprovedBy(req.getApprovedBy());
        history.setSupportingDocumentRef(req.getSupportingDocumentRef());
        ownershipHistoryRepo.save(history);

        firm.setFranchiseeId(req.getNewFranchiseeId());
        firm = firmRepo.save(firm);

        return buildFirmResponse(firm);
    }

    private void applyFirmFields(Firm firm, CreateFirmRequest req) {
        if (req.getName() != null) firm.setName(req.getName());
        if (req.getFirmType() != null) firm.setFirmType(req.getFirmType());
        if (req.getGstNumber() != null) firm.setGstNumber(req.getGstNumber());
        if (req.getPanNumber() != null) firm.setPanNumber(req.getPanNumber());
        if (req.getBankAccountNumber() != null) firm.setBankAccountNumber(req.getBankAccountNumber());
        if (req.getBankIfsc() != null) firm.setBankIfsc(req.getBankIfsc());
        if (req.getBankAccountHolder() != null) firm.setBankAccountHolder(req.getBankAccountHolder());
        if (req.getBankName() != null) firm.setBankName(req.getBankName());
        if (req.getAddressLine1() != null) firm.setAddressLine1(req.getAddressLine1());
        if (req.getAddressLine2() != null) firm.setAddressLine2(req.getAddressLine2());
        if (req.getCity() != null) firm.setCity(req.getCity());
        if (req.getState() != null) firm.setState(req.getState());
        if (req.getPincode() != null) firm.setPincode(req.getPincode());
        if (req.getCountry() != null) firm.setCountry(req.getCountry());
    }

    private Firm requireFirm(Long firmId) {
        return firmRepo.findById(firmId)
                .orElseThrow(() -> new FirmNotFoundException(firmId));
    }

    private Franchisee requireFranchisee(Long franchiseeId) {
        return franchiseeRepo.findById(franchiseeId)
                .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));
    }

    private void assertFirmOwner(Firm firm, Long callerUserId) {
        Franchisee franchisee = requireFranchisee(firm.getFranchiseeId());
        assertFranchiseeOwner(franchisee, callerUserId);
    }

    private void assertFranchiseeOwner(Franchisee franchisee, Long callerUserId) {
        if (!franchisee.getUserId().equals(callerUserId)) {
            throw new ProfileAccessDeniedException("You do not have access to this firm");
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

    private FirmResponse buildFirmResponse(Firm firm) {
        FirmResponse r = FirmResponse.from(firm);
        List<SalonResponse> salons = salonRepo.findCurrentSalonsByFirmId(firm.getId())
                .stream()
                .map(s -> {
                    SalonResponse sr = SalonResponse.from(s);
                    sr.setCurrentFirmId(firm.getId());
                    return sr;
                })
                .collect(Collectors.toList());
        r.setSalons(salons);
        return r;
    }
}
