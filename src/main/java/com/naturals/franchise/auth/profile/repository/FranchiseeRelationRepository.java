package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.FranchiseeRelation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FranchiseeRelationRepository extends JpaRepository<FranchiseeRelation, Long> {
    List<FranchiseeRelation> findByFranchiseeId(Long franchiseeId);
    void deleteByFranchiseeIdAndId(Long franchiseeId, Long id);
    boolean existsByFranchiseeIdAndId(Long franchiseeId, Long id);
    long countByFranchiseeId(Long franchiseeId);
}
