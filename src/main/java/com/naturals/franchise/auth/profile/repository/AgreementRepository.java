package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.Agreement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Schema-only in this module — repository provided for future modules.
public interface AgreementRepository extends JpaRepository<Agreement, Long> {
    List<Agreement> findByFirmId(Long firmId);
    List<Agreement> findByFirmIdAndSalonId(Long firmId, Long salonId);
}
