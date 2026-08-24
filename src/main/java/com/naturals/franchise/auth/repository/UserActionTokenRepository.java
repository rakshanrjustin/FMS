package com.naturals.franchise.auth.repository;

import com.naturals.franchise.auth.entity.UserActionToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserActionTokenRepository extends JpaRepository<UserActionToken, Long> {

    Optional<UserActionToken> findByTokenHash(String tokenHash);
}
