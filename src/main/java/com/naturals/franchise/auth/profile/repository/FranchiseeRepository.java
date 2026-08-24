package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.Franchisee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FranchiseeRepository extends JpaRepository<Franchisee, Long> {
    Optional<Franchisee> findByUserId(Long userId);
    boolean existsByUserId(Long userId);
}
