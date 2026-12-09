package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LenderUserMapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface LenderUserMappingRepositoryCustom {
    
    Page<LenderUserMapping> findWithSearchCriteria(
            Long lenderId,
            Long borrowerId,
            String borrowerPhoneNumber,
            String borrowerName,
            String borrowerBusinessName,
            String borrowerOwnBusinessName,
            String lenderName,
            String lenderPhoneNumber,
            String searchValue,
            Pageable pageable
    );
    
    List<LenderUserMapping> findByFieldLike(String fieldName, String value);
    
    List<LenderUserMapping> findByFieldEquals(String fieldName, Object value);
    
    List<LenderUserMapping> findByFieldNotEquals(String fieldName, Object value);
    
    Page<LenderUserMapping> findByLenderIdWithSearch(Long lenderId, String searchValue, Pageable pageable);

}