package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.Franchisee;
import com.naturals.franchise.auth.profile.enums.SectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FranchiseeRepository extends JpaRepository<Franchisee, Long> {
    Optional<Franchisee> findByUserId(Long userId);
    boolean existsByUserId(Long userId);

    @Query("SELECT f FROM Franchisee f WHERE EXISTS (" +
           "SELECT s FROM ProfileSectionStatus s " +
           "WHERE s.franchiseeId = f.id AND s.status = :status)")
    Page<Franchisee> findByAnySectionStatus(@Param("status") SectionStatus status, Pageable pageable);
}
