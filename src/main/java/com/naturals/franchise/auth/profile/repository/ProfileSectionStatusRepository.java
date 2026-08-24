package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.ProfileSectionStatus;
import com.naturals.franchise.auth.profile.enums.ProfileSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProfileSectionStatusRepository extends JpaRepository<ProfileSectionStatus, Long> {
    List<ProfileSectionStatus> findByFranchiseeId(Long franchiseeId);
    Optional<ProfileSectionStatus> findByFranchiseeIdAndSectionName(Long franchiseeId, ProfileSection section);
}
