package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.ImportantDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ImportantDateRepository extends JpaRepository<ImportantDate, Long> {

    List<ImportantDate> findByEntityTypeAndEntityId(String entityType, Long entityId);

    // Find all yearly dates whose month/day falls within the next N days from today.
    // For ONCE dates, just check the absolute date_value.
    @Query("SELECT d FROM ImportantDate d WHERE " +
           "(d.recurrence = 'ONCE' AND d.dateValue BETWEEN :today AND :horizon) OR " +
           "(d.recurrence = 'YEARLY' AND " +
           " FUNCTION('MONTH', d.dateValue) * 100 + FUNCTION('DAY', d.dateValue) " +
           " BETWEEN FUNCTION('MONTH', :today) * 100 + FUNCTION('DAY', :today) " +
           "     AND FUNCTION('MONTH', :horizon) * 100 + FUNCTION('DAY', :horizon))")
    List<ImportantDate> findDueWithinNextNDays(@Param("today") LocalDate today,
                                               @Param("horizon") LocalDate horizon);

    void deleteByEntityTypeAndEntityId(String entityType, Long entityId);
}
