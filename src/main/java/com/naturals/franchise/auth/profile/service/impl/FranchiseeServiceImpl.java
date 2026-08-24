package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.request.CreateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.request.FranchiseeRelationRequest;
import com.naturals.franchise.auth.profile.dto.request.UpdateFranchiseeRequest;
import com.naturals.franchise.auth.profile.dto.response.FirmResponse;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeRelationResponse;
import com.naturals.franchise.auth.profile.dto.response.FranchiseeResponse;
import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusResponse;
import com.naturals.franchise.auth.profile.dto.response.SalonResponse;
import com.naturals.franchise.auth.profile.entity.Firm;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.entity.Salon;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.exception.ProfileAccessDeniedException;
import com.naturals.franchise.auth.profile.exception.ProfileValidationException;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatusHistory;
import com.naturals.franchise.auth.profile.repository.FirmRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRelationRepository;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusHistoryRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.repository.SalonRepository;
import com.naturals.franchise.auth.profile.service.FranchiseeService;
import com.naturals.franchise.auth.profile.service.ImportantDateService;
import com.naturals.franchise.auth.profile.service.NotificationDispatchService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class FranchiseeServiceImpl implements FranchiseeService {

    private final FranchiseeRepository franchiseeRepo;
    private final FranchiseeRelationRepository relationRepo;
    private final FirmRepository firmRepo;
    private final SalonRepository salonRepo;
    private final ProfileSectionStatusRepository sectionRepo;
    private final ProfileSectionStatusHistoryRepository historyRepo;
    private final ProfileSubmitValidator submitValidator;
    private final ImportantDateService importantDateService;
    private final NotificationDispatchService notificationService;

    public FranchiseeServiceImpl(FranchiseeRepository franchiseeRepo,
                                 FranchiseeRelationRepository relationRepo,
                                 FirmRepository firmRepo,
                                 SalonRepository salonRepo,
                                 ProfileSectionStatusRepository sectionRepo,
                                 ProfileSectionStatusHistoryRepository historyRepo,
                                 ProfileSubmitValidator submitValidator,
                                 ImportantDateService importantDateService,
                                 NotificationDispatchService notificationService) {
        this.franchiseeRepo = franchiseeRepo;
        this.relationRepo = relationRepo;
        this.firmRepo = firmRepo;
        this.salonRepo = salonRepo;
        this.sectionRepo = sectionRepo;
        this.historyRepo = historyRepo;
        this.submitValidator = submitValidator;
        this.importantDateService = importantDateService;
        this.notificationService = notificationService;
    }

    @Override
    public FranchiseeResponse create(CreateFranchiseeRequest req, Long userId) {
        if (franchiseeRepo.existsByUserId(userId)) {
            throw new ProfileValidationException(
                    List.of("A franchisee profile already exists for this user"));
        }

        Franchisee f = new Franchisee();
        f.setUserId(userId);
        f.setFranchiseeType(req.getFranchiseeType());
        f = franchiseeRepo.save(f);

        for (ProfileSection section : ProfileSection.values()) {
            ProfileSectionStatus s = new ProfileSectionStatus();
            s.setFranchiseeId(f.getId());
            s.setSectionName(section);
            s.setStatus(SectionStatus.DRAFT);
            sectionRepo.save(s);
        }

        return buildResponse(f);
    }

    @Override
    @Transactional(readOnly = true)
    public FranchiseeResponse getById(Long id) {
        Franchisee f = franchiseeRepo.findById(id)
                .orElseThrow(() -> new FranchiseeNotFoundException(id));
        return buildResponse(f);
    }

    @Override
    public FranchiseeResponse update(Long id, UpdateFranchiseeRequest req, Long callerUserId) {
        Franchisee f = franchiseeRepo.findById(id)
                .orElseThrow(() -> new FranchiseeNotFoundException(id));
        assertOwner(f, callerUserId);

        if (req.getPanNumber() != null) f.setPanNumber(req.getPanNumber());
        if (req.getDateOfBirth() != null) f.setDateOfBirth(req.getDateOfBirth());
        if (req.getCompanyRegistrationNumber() != null)
            f.setCompanyRegistrationNumber(req.getCompanyRegistrationNumber());
        if (req.getAddressLine1() != null) f.setAddressLine1(req.getAddressLine1());
        if (req.getAddressLine2() != null) f.setAddressLine2(req.getAddressLine2());
        if (req.getCity() != null) f.setCity(req.getCity());
        if (req.getState() != null) f.setState(req.getState());
        if (req.getPincode() != null) f.setPincode(req.getPincode());
        if (req.getCountry() != null) f.setCountry(req.getCountry());
        if (req.getRelationsConsentGiven() != null)
            f.setRelationsConsentGiven(req.getRelationsConsentGiven());

        resetSectionToDraftIfRejected(id, ProfileSection.FRANCHISEE_INFO);

        return buildResponse(franchiseeRepo.save(f));
    }

    @Override
    public FranchiseeResponse submit(Long id, Long callerUserId) {
        Franchisee f = franchiseeRepo.findById(id)
                .orElseThrow(() -> new FranchiseeNotFoundException(id));
        assertOwner(f, callerUserId);

        submitValidator.validate(f);

        List<ProfileSectionStatus> statuses = sectionRepo.findByFranchiseeId(id);
        for (ProfileSectionStatus s : statuses) {
            if (s.getStatus() == SectionStatus.DRAFT || s.getStatus() == SectionStatus.REJECTED) {
                SectionStatus oldStatus = s.getStatus();
                s.setStatus(SectionStatus.SUBMITTED);
                s.setRejectionReason(null);
                s.setUpdatedBy(callerUserId);
                sectionRepo.save(s);
                recordHistory(id, s.getSectionName(), oldStatus, SectionStatus.SUBMITTED, callerUserId, null);
            }
        }

        notificationService.notifyFranchiseeSubmitted(id);

        return buildResponse(f);
    }

    @Override
    public FranchiseeRelationResponse addRelation(Long franchiseeId, FranchiseeRelationRequest req,
                                                  Long callerUserId) {
        Franchisee f = franchiseeRepo.findById(franchiseeId)
                .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));
        assertOwner(f, callerUserId);

        FranchiseeRelation rel = new FranchiseeRelation();
        rel.setFranchiseeId(franchiseeId);
        applyRelationFields(rel, req);
        rel = relationRepo.save(rel);

        importantDateService.syncRelationDates(rel);
        resetSectionToDraftIfRejected(franchiseeId, ProfileSection.RELATIONS);

        return FranchiseeRelationResponse.from(rel);
    }

    @Override
    public FranchiseeRelationResponse updateRelation(Long franchiseeId, Long relId,
                                                     FranchiseeRelationRequest req, Long callerUserId) {
        Franchisee f = franchiseeRepo.findById(franchiseeId)
                .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));
        assertOwner(f, callerUserId);

        FranchiseeRelation rel = relationRepo.findById(relId)
                .filter(r -> r.getFranchiseeId().equals(franchiseeId))
                .orElseThrow(() -> new FranchiseeNotFoundException(
                        "Relation " + relId + " not found for franchisee " + franchiseeId));

        applyRelationFields(rel, req);
        rel = relationRepo.save(rel);

        importantDateService.syncRelationDates(rel);
        resetSectionToDraftIfRejected(franchiseeId, ProfileSection.RELATIONS);

        return FranchiseeRelationResponse.from(rel);
    }

    @Override
    public void deleteRelation(Long franchiseeId, Long relId, Long callerUserId) {
        Franchisee f = franchiseeRepo.findById(franchiseeId)
                .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));
        assertOwner(f, callerUserId);

        if (!relationRepo.existsByFranchiseeIdAndId(franchiseeId, relId)) {
            throw new FranchiseeNotFoundException(
                    "Relation " + relId + " not found for franchisee " + franchiseeId);
        }

        importantDateService.deleteRelationDates(relId);
        relationRepo.deleteByFranchiseeIdAndId(franchiseeId, relId);
        resetSectionToDraftIfRejected(franchiseeId, ProfileSection.RELATIONS);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FranchiseeResponse> listFranchisees(SectionStatus sectionStatus, Pageable pageable) {
        Page<Franchisee> page = (sectionStatus != null)
                ? franchiseeRepo.findByAnySectionStatus(sectionStatus, pageable)
                : franchiseeRepo.findAll(pageable);
        return page.map(this::buildResponse);
    }

    private void applyRelationFields(FranchiseeRelation rel, FranchiseeRelationRequest req) {
        rel.setName(req.getName());
        rel.setRelationType(req.getRelationType());
        rel.setDateOfBirth(req.getDateOfBirth());
        rel.setAnniversaryDate(req.getAnniversaryDate());
        rel.setPhone(req.getPhone());
    }

    private void assertOwner(Franchisee f, Long callerUserId) {
        if (!f.getUserId().equals(callerUserId)) {
            throw new ProfileAccessDeniedException("You do not have access to this franchisee profile");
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

    private void recordHistory(Long franchiseeId, ProfileSection section,
                               SectionStatus oldStatus, SectionStatus newStatus,
                               Long changedBy, String reason) {
        ProfileSectionStatusHistory h = new ProfileSectionStatusHistory();
        h.setFranchiseeId(franchiseeId);
        h.setSectionName(section);
        h.setOldStatus(oldStatus);
        h.setNewStatus(newStatus);
        h.setChangedBy(changedBy);
        h.setReason(reason);
        historyRepo.save(h);
    }

    private FranchiseeResponse buildResponse(Franchisee f) {
        List<ProfileSectionStatusResponse> sections = sectionRepo.findByFranchiseeId(f.getId())
                .stream().map(ProfileSectionStatusResponse::from).collect(Collectors.toList());

        List<FranchiseeRelationResponse> relations = relationRepo.findByFranchiseeId(f.getId())
                .stream().map(FranchiseeRelationResponse::from).collect(Collectors.toList());

        List<FirmResponse> firms = firmRepo.findByFranchiseeId(f.getId()).stream()
                .map(firm -> {
                    FirmResponse fr = FirmResponse.from(firm);
                    List<SalonResponse> salons = salonRepo.findCurrentSalonsByFirmId(firm.getId())
                            .stream()
                            .map(s -> {
                                SalonResponse sr = SalonResponse.from(s);
                                sr.setCurrentFirmId(firm.getId());
                                return sr;
                            })
                            .collect(Collectors.toList());
                    fr.setSalons(salons);
                    return fr;
                })
                .collect(Collectors.toList());

        FranchiseeResponse resp = FranchiseeResponse.from(f);
        resp.setSections(sections);
        resp.setRelations(relations);
        resp.setFirms(firms);
        return resp;
    }
}
