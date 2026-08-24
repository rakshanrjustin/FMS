package com.naturals.franchise.auth.repository;

import com.naturals.franchise.auth.entity.LoginAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginAuditLogRepository extends JpaRepository<LoginAuditLog, Long> {
}
