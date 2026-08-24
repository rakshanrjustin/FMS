package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.SalonFirmHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SalonFirmHistoryRepository extends JpaRepository<SalonFirmHistory, Long> {

    // The currently active assignment for a salon (end_date IS NULL)
    Optional<SalonFirmHistory> findBySalonIdAndEndDateIsNull(Long salonId);

    List<SalonFirmHistory> findBySalonIdOrderByStartDateDesc(Long salonId);
}
