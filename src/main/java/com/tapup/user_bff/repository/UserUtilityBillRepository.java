package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserUtilityBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserUtilityBillRepository extends JpaRepository<UserUtilityBill, Long> {
    List<UserUtilityBill> findByUserId(Long userId);
    Optional<UserUtilityBill> findByUserIdAndUtilityBillAttributeId(Long userId, Long utilityBillAttributeId);
    boolean existsByUserIdAndUtilityBillAttributeId(Long userId, Long utilityBillAttributeId);
}