package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.FranchiseeOwnershipHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FranchiseeOwnershipHistoryRepository extends JpaRepository<FranchiseeOwnershipHistory, Long> {
    List<FranchiseeOwnershipHistory> findByFirmIdOrderByTransferDateDesc(Long firmId);
}
