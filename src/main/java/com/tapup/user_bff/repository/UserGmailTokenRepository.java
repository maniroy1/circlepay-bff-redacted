package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserGmailToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserGmailTokenRepository extends JpaRepository<UserGmailToken, Long> {
    Optional<UserGmailToken> findByUserId(Long userId);
    Optional<UserGmailToken> findByEmail(String email);
} 