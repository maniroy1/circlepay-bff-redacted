package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserBillHash;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserBillHashRepository extends JpaRepository<UserBillHash, Long> {
    Optional<UserBillHash> findByContentHash(String contentHash);
    Optional<UserBillHash> findByUserIdAndContentHash(Long userId, String contentHash);
} 