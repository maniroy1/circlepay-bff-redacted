package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LoanApproval;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LoanApprovalRepository extends PagingAndSortingRepository<LoanApproval, Long>, CrudRepository<LoanApproval, Long> {

    Optional<LoanApproval> findByLoanId(Long loanId);

    List<LoanApproval> findByLoanIdOrderByLastApprovalDateDesc(Long loanId);

    @Query("SELECT la FROM LoanApproval la WHERE la.lastApprovalDate = :lastApprovalDate")
    List<LoanApproval> findByLastApprovalDate(@Param("lastApprovalDate") LocalDate lastApprovalDate);

    @Query("SELECT la FROM LoanApproval la WHERE la.lastApprovalDate BETWEEN :startDate AND :endDate ORDER BY la.lastApprovalDate DESC")
    List<LoanApproval> findByLastApprovalDateBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT la FROM LoanApproval la WHERE la.isApproved = :isApproved")
    List<LoanApproval> findByIsApproved(@Param("isApproved") Boolean isApproved);

    @Query("SELECT la FROM LoanApproval la WHERE la.loanId = :loanId AND la.isApproved = :isApproved ORDER BY la.lastApprovalDate DESC")
    List<LoanApproval> findByLoanIdAndIsApproved(@Param("loanId") Long loanId, @Param("isApproved") Boolean isApproved);
    
    @Query("SELECT la FROM LoanApproval la WHERE la.isApproved = :isApproved AND la.lastApprovalDate = :lastApprovalDate")
    List<LoanApproval> findByIsApprovedAndLastApprovalDate(@Param("isApproved") Boolean isApproved, @Param("lastApprovalDate") LocalDate lastApprovalDate);

    @Query("SELECT la FROM LoanApproval la WHERE la.actionDate = :today AND la.isApproved = false AND (la.isProcessed IS NULL OR la.isProcessed = false)")
    List<LoanApproval> findTodaysRejectedUnprocessedApprovals(@Param("today") LocalDate today);
}