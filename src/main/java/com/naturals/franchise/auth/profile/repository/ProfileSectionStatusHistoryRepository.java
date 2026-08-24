package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.ProfileSectionStatusHistory;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfileSectionStatusHistoryRepository extends JpaRepository<ProfileSectionStatusHistory, Long> {
    List<ProfileSectionStatusHistory> findByFranchiseeIdAndSectionNameOrderByChangedAtDesc(
            Long franchiseeId, ProfileSection sectionName);
}
