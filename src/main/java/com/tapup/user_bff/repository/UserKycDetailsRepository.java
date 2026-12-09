package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserKycDetails;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserKycDetailsRepository extends JpaRepository<UserKycDetails, Long> {
    
    List<UserKycDetails> findByUserId(Long userId);
    
    List<UserKycDetails> findByUserIdAndBusinessTypeId(Long userId, Long businessTypeId);
    
    Optional<UserKycDetails> findByUserIdAndBusinessKycIdentifier(Long userId, String businessKycIdentifier);
    
    List<UserKycDetails> findByStatus(String status);
    
    boolean existsByUserIdAndBusinessKycIdentifier(Long userId, String businessKycIdentifier);
}