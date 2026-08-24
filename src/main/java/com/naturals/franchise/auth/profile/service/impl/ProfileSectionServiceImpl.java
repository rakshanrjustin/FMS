package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusHistoryResponse;
import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusResponse;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatusHistory;
import com.naturals.franchise.auth.profile.enums.FranchiseeStatus;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusHistoryRepository;
import com.naturals.franchise.auth.profile.repository.ProfileSectionStatusRepository;
import com.naturals.franchise.auth.profile.service.NotificationDispatchService;
import com.naturals.franchise.auth.profile.service.ProfileSectionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProfileSectionServiceImpl implements ProfileSectionService {

    private final ProfileSectionStatusRepository sectionRepo;
    private final ProfileSectionStatusHistoryRepository historyRepo;
    private final FranchiseeRepository franchiseeRepo;
    private final NotificationDispatchService notificationService;

    public ProfileSectionServiceImpl(ProfileSectionStatusRepository sectionRepo,
                                     ProfileSectionStatusHistoryRepository historyRepo,
                                     FranchiseeRepository franchiseeRepo,
                                     NotificationDispatchService notificationService) {
        this.sectionRepo = sectionRepo;
        this.historyRepo = historyRepo;
        this.franchiseeRepo = franchiseeRepo;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfileSectionStatusResponse> getSectionStatuses(Long franchiseeId) {
        return sectionRepo.findByFranchiseeId(franchiseeId)
                .stream()
                .map(ProfileSectionStatusResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfileSectionStatusHistoryResponse> getSectionHistory(Long franchiseeId, ProfileSection section) {
        return historyRepo.findByFranchiseeIdAndSectionNameOrderByChangedAtDesc(franchiseeId, section)
                .stream()
                .map(ProfileSectionStatusHistoryResponse::from)
                .collect(Collectors.toList());
    }

    @Override
    public ProfileSectionStatusResponse verifySection(Long franchiseeId, ProfileSection section, Long adminUserId) {
        ProfileSectionStatus status = requireSectionStatus(franchiseeId, section);

        SectionStatus oldStatus = status.getStatus();
        status.setStatus(SectionStatus.VERIFIED);
        status.setRejectionReason(null);
        status.setUpdatedBy(adminUserId);
        sectionRepo.save(status);

        recordHistory(franchiseeId, section, oldStatus, SectionStatus.VERIFIED, adminUserId, null);
        flipToOnboardedIfAllVerified(franchiseeId);
        notificationService.notifySectionVerified(franchiseeId, section);

        return ProfileSectionStatusResponse.from(status);
    }

    @Override
    public ProfileSectionStatusResponse rejectSection(Long franchiseeId, ProfileSection section,
                                                      String reason, Long adminUserId) {
        ProfileSectionStatus status = requireSectionStatus(franchiseeId, section);

        SectionStatus oldStatus = status.getStatus();
        status.setStatus(SectionStatus.REJECTED);
        status.setRejectionReason(reason);
        status.setUpdatedBy(adminUserId);
        sectionRepo.save(status);

        recordHistory(franchiseeId, section, oldStatus, SectionStatus.REJECTED, adminUserId, reason);

        if (oldStatus == SectionStatus.VERIFIED) {
            flipToIncompleteIfOnboarded(franchiseeId);
        }

        notificationService.notifySectionRejected(franchiseeId, section, reason);

        return ProfileSectionStatusResponse.from(status);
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

    private ProfileSectionStatus requireSectionStatus(Long franchiseeId, ProfileSection section) {
        return sectionRepo.findByFranchiseeIdAndSectionName(franchiseeId, section)
                .orElseThrow(() -> new FranchiseeNotFoundException(
                        "Section " + section + " not found for franchisee " + franchiseeId));
    }

    private void flipToOnboardedIfAllVerified(Long franchiseeId) {
        List<ProfileSectionStatus> all = sectionRepo.findByFranchiseeId(franchiseeId);
        boolean allVerified = all.size() == ProfileSection.values().length
                && all.stream().allMatch(s -> s.getStatus() == SectionStatus.VERIFIED);
        if (allVerified) {
            Franchisee f = franchiseeRepo.findById(franchiseeId)
                    .orElseThrow(() -> new FranchiseeNotFoundException(franchiseeId));
            f.setOverallStatus(FranchiseeStatus.ONBOARDED);
            franchiseeRepo.save(f);
            notificationService.notifyOnboarded(franchiseeId);
        }
    }

    private void flipToIncompleteIfOnboarded(Long franchiseeId) {
        franchiseeRepo.findById(franchiseeId).ifPresent(f -> {
            if (f.getOverallStatus() == FranchiseeStatus.ONBOARDED) {
                f.setOverallStatus(FranchiseeStatus.INCOMPLETE);
                franchiseeRepo.save(f);
            }
        });
    }
}
