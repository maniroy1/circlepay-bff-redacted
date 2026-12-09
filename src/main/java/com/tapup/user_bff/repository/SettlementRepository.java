package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.Settlement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SettlementRepository extends PagingAndSortingRepository<Settlement, Long>, CrudRepository<Settlement, Long> {

    Optional<Settlement> findByBankUtrNo(String bankUtrNo);

    Optional<Settlement> findByCirclePayTransactionId(String circlePayTransactionId);

    Optional<Settlement> findByRepaymentScheduleId(Long repaymentScheduleId);

    List<Settlement> findByCustomerPhone(String customerPhone);

    @Query("SELECT s FROM Settlement s WHERE s.settlementDate BETWEEN :startDate AND :endDate")
    Page<Settlement> findBySettlementDateBetween(@Param("startDate") LocalDate startDate, 
                                                 @Param("endDate") LocalDate endDate, 
                                                 Pageable pageable);

    @Query("SELECT s FROM Settlement s WHERE s.collectionBy = :collectionBy")
    Page<Settlement> findByCollectionBy(@Param("collectionBy") String collectionBy, Pageable pageable);

    @Query("SELECT s FROM Settlement s WHERE s.customerPhone = :customerPhone ORDER BY s.settlementDate DESC")
    Page<Settlement> findByCustomerPhoneOrderBySettlementDateDesc(@Param("customerPhone") String customerPhone, 
                                                                  Pageable pageable);

    @Query("SELECT s FROM Settlement s WHERE s.settlementDate = :settlementDate")
    Page<Settlement> findBySettlementDate(@Param("settlementDate") LocalDate settlementDate, Pageable pageable);

    @Query("SELECT DISTINCT s.lenderId FROM Settlement s WHERE s.settlementDate = :settlementDate AND s.lenderId IS NOT NULL")
    List<Long> findDistinctLenderIdsBySettlementDate(@Param("settlementDate") LocalDate settlementDate);

    @Query("SELECT s FROM Settlement s WHERE s.settlementDate = :settlementDate AND s.lenderId = :lenderId ORDER BY s.createdAt ASC")
    List<Settlement> findBySettlementDateAndLenderId(@Param("settlementDate") LocalDate settlementDate, 
                                                     @Param("lenderId") Long lenderId);

    @Query("SELECT DISTINCT s.lenderId FROM Settlement s WHERE (s.emailSent IS NULL OR s.emailSent = false) AND s.lenderId IS NOT NULL")
    List<Long> findDistinctLenderIdsWithEmailNotSent();

    @Query("SELECT s FROM Settlement s WHERE s.lenderId = :lenderId AND (s.emailSent IS NULL OR s.emailSent = false) ORDER BY s.createdAt ASC")
    List<Settlement> findByLenderIdWithEmailNotSent(@Param("lenderId") Long lenderId);
}