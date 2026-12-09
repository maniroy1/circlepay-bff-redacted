package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.BusinessType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BusinessTypeRepository extends JpaRepository<BusinessType, Long> {
    
    Optional<BusinessType> findByIdentifier(String identifier);
    
    boolean existsByIdentifier(String identifier);
}