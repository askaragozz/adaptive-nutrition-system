package com.nutrition.auth;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserSessionRepository extends JpaRepository<UserSession, Long> {
    Optional<UserSession> findByRefreshTokenHash(String email);
    @Transactional
    void deleteByRefreshTokenHash(String email);
    @Transactional
    void deleteByUserId(Long userId);
}
