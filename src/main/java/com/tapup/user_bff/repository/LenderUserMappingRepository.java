package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LenderUserMapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LenderUserMappingRepository extends PagingAndSortingRepository<LenderUserMapping, Long>, CrudRepository<LenderUserMapping, Long>, LenderUserMappingRepositoryCustom {

    Optional<LenderUserMapping> findByLenderIdAndBorrowerIdAndBorrowerPhoneNumber(Long lenderId, Long borrowerId, String borrowerPhoneNumber);

    List<LenderUserMapping> findByLenderIdAndBorrowerBusinessName(Long lenderId, String borrowerBusinessName);
    
    List<LenderUserMapping> findByLenderId(Long lenderId);
    
    List<LenderUserMapping> findByBorrowerId(Long borrowerId);
    
    List<LenderUserMapping> findByBorrowerPhoneNumber(String borrowerPhoneNumber);
    
    @Query("SELECT lum FROM LenderUserMapping lum WHERE lum.lenderId = :lenderId AND lum.borrowerId = :borrowerId")
    Optional<LenderUserMapping> findByLenderIdAndBorrowerId(@Param("lenderId") Long lenderId, @Param("borrowerId") Long borrowerId);
    
    @Query("SELECT lum FROM LenderUserMapping lum WHERE lum.lenderId = :lenderId")
    Page<LenderUserMapping> findByLenderIdWithPagination(@Param("lenderId") Long lenderId, Pageable pageable);
    
    @Query("SELECT lum FROM LenderUserMapping lum WHERE lum.borrowerId = :borrowerId")
    Page<LenderUserMapping> findByBorrowerIdWithPagination(@Param("borrowerId") Long borrowerId, Pageable pageable);

}