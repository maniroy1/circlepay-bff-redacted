package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.BusinessKycMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusinessKycMasterRepository extends JpaRepository<BusinessKycMaster, Long> {
    
    Optional<BusinessKycMaster> findByIdentifier(String identifier);
    
    boolean existsByIdentifier(String identifier);
    
    List<BusinessKycMaster> findByBusinessTypeId(Long businessTypeId);
    
    List<BusinessKycMaster> findByType(String type);
}