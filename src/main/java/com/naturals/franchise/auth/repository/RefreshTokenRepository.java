package com.naturals.franchise.auth.repository;

import com.naturals.franchise.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByFamilyIdAndRevokedFalse(String familyId);

    List<RefreshToken> findByUserIdAndRevokedFalse(Long userId);
}
