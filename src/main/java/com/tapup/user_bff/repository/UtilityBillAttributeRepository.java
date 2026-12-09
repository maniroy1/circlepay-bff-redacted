package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UtilityBillAttribute;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UtilityBillAttributeRepository extends JpaRepository<UtilityBillAttribute, Long> {
    List<UtilityBillAttribute> findByBillCategoryId(Long billCategoryId);
    Optional<UtilityBillAttribute> findBySetuId(String setuId);
    Page<UtilityBillAttribute> findByBillCategoryId(Long billCategoryId, Pageable pageable);
} 