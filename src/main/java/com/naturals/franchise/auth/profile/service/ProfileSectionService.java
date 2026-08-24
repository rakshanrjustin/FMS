package com.naturals.franchise.auth.profile.service;

import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusHistoryResponse;
import com.naturals.franchise.auth.profile.dto.response.ProfileSectionStatusResponse;
import com.naturals.franchise.auth.profile.enums.ProfileSection;

import java.util.List;

public interface ProfileSectionService {
    List<ProfileSectionStatusResponse> getSectionStatuses(Long franchiseeId);
    ProfileSectionStatusResponse verifySection(Long franchiseeId, ProfileSection section, Long adminUserId);
    ProfileSectionStatusResponse rejectSection(Long franchiseeId, ProfileSection section, String reason, Long adminUserId);
    List<ProfileSectionStatusHistoryResponse> getSectionHistory(Long franchiseeId, ProfileSection section);
}
