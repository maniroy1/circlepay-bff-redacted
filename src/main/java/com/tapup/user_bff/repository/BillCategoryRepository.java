package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.BillCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BillCategoryRepository extends JpaRepository<BillCategory, Long> {
    Optional<BillCategory> findByCode(String code);
    List<BillCategory> findByIsActiveTrue();
} 