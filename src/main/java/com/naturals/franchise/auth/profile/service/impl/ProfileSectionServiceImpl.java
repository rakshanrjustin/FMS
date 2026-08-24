package com.naturals.franchise.auth.profile.service.impl;

import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusResponse;
import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.enums.FranchiseeStatus;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import com.naturals.franchise.auth.profile.exception.FranchiseeNotFoundException;
import com.naturals.franchise.auth.profile.repository.FranchiseeRepository;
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
    private final FranchiseeRepository franchiseeRepo;
    private final NotificationDispatchService notificationService;

    public ProfileSectionServiceImpl(ProfileSectionStatusRepository sectionRepo,
                                     FranchiseeRepository franchiseeRepo,
                                     NotificationDispatchService notificationService) {
        this.sectionRepo = sectionRepo;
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
    public ProfileSectionStatusResponse verifySection(Long franchiseeId, ProfileSection section, Long adminUserId) {
        ProfileSectionStatus status = requireSectionStatus(franchiseeId, section);

        status.setStatus(SectionStatus.VERIFIED);
        status.setRejectionReason(null);
        status.setUpdatedBy(adminUserId);
        sectionRepo.save(status);

        flipToOnboardedIfAllVerified(franchiseeId);
        notificationService.notifySectionVerified(franchiseeId, section);

        return ProfileSectionStatusResponse.from(status);
    }

    @Override
    public ProfileSectionStatusResponse rejectSection(Long franchiseeId, ProfileSection section,
                                                      String reason, Long adminUserId) {
        ProfileSectionStatus status = requireSectionStatus(franchiseeId, section);

        status.setStatus(SectionStatus.REJECTED);
        status.setRejectionReason(reason);
        status.setUpdatedBy(adminUserId);
        sectionRepo.save(status);

        notificationService.notifySectionRejected(franchiseeId, section, reason);

        return ProfileSectionStatusResponse.from(status);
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
}
