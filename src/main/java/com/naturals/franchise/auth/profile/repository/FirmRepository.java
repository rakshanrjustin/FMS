package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.Firm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FirmRepository extends JpaRepository<Firm, Long> {
    List<Firm> findByFranchiseeId(Long franchiseeId);
    boolean existsByIdAndFranchiseeId(Long id, Long franchiseeId);
}
