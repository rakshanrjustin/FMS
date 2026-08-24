package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.Salon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SalonRepository extends JpaRepository<Salon, Long> {

    // Find all salons currently assigned to a specific firm
    @Query("SELECT s FROM Salon s JOIN SalonFirmHistory sfh ON sfh.salonId = s.id " +
           "WHERE sfh.firmId = :firmId AND sfh.endDate IS NULL")
    List<Salon> findCurrentSalonsByFirmId(@Param("firmId") Long firmId);

    // Find all salons belonging to any firm owned by a specific franchisee
    @Query("SELECT s FROM Salon s JOIN SalonFirmHistory sfh ON sfh.salonId = s.id " +
           "JOIN Firm f ON f.id = sfh.firmId " +
           "WHERE f.franchiseeId = :franchiseeId AND sfh.endDate IS NULL")
    List<Salon> findCurrentSalonsByFranchiseeId(@Param("franchiseeId") Long franchiseeId);
}
