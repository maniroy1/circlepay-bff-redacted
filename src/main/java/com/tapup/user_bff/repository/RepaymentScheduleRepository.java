package com.tapup.user_bff.repository;

import com.tapup.user_bff.dto.repayments.TotalRepaymentDto;
import com.tapup.user_bff.model.RepaymentSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepaymentScheduleRepository extends PagingAndSortingRepository<RepaymentSchedule, Long>, CrudRepository<RepaymentSchedule, Long>, JpaSpecificationExecutor<RepaymentSchedule> {


    @Query("from RepaymentSchedule rs where DATE(rs.repaymentDateExpected) = :date")
    public Page<RepaymentSchedule> findByDate(@Param("date") LocalDate date,  Pageable pageable);


    @Query("from RepaymentSchedule rs where DATE(rs.repaymentDateExpected) = :date and rs.status = :status")
    public Page<RepaymentSchedule> findByDateAndStatus(@Param("date") LocalDate date, @Param("status") String status, Pageable pageable);

    @Query("from RepaymentSchedule rs where rs.status = :status")
    public Page<RepaymentSchedule> findByStatus(@Param("status") String status, Pageable pageable);

    @Query("from RepaymentSchedule rs where DATE(rs.repaymentDateExpected) = :date and rs.loanId = :loanId")
    public Page<RepaymentSchedule> findByOriginalDateAndLoanId(@Param("date") LocalDate date, @Param("loanId") Long loanId, Pageable pageable);

    @Query("from RepaymentSchedule rs where DATE(rs.updatedDateExpected) = :date and rs.loanId = :loanId")
    public Page<RepaymentSchedule> findByDateAndLoanId(@Param("date") LocalDate date, @Param("loanId") Long loanId, Pageable pageable);

    @Query("from RepaymentSchedule rs where DATE(rs.updatedDateExpected) = :date and rs.status IN :statuses")
    public Page<RepaymentSchedule> findByDateAndStatuses(@Param("date") LocalDate date, @Param("statuses") List<String> statuses, Pageable pageable);

    @Query("from RepaymentSchedule rs where DATE(rs.updatedDateExpected) = :date and partner = :partner and rs.status IN :statuses")
    public Page<RepaymentSchedule> findByDateAndStatusesAndPartner(@Param("date") LocalDate date, @Param("statuses") List<String> statuses,
                                                                   @Param("partner") String partner , Pageable pageable);

    @Query("from RepaymentSchedule rs where DATE(rs.updatedDateExpected) = :date and partner = :partner and rs.status IN :statuses and rs.retryCount <= :maxRetryCount")
    public Page<RepaymentSchedule> findByDateAndStatusesAndPartnerWithRetryLimit(@Param("date") LocalDate date, @Param("statuses") List<String> statuses,
                                                                                 @Param("partner") String partner, @Param("maxRetryCount") Integer maxRetryCount, Pageable pageable);

    @Query("from RepaymentSchedule rs where rs.loanId = :loanId and rs.status IN :statuses")
    public List<RepaymentSchedule> findByLoanIdAndStatuses(@Param("loanId") Long loanId, @Param("statuses") List<String> statuses);

    @Query(value = "SELECT " +
            " sum(rs.repayment_amount_expected) as total" +
            " from repayment_schedule rs join loans l on l.id = rs.loan_id" +
            " where l.borrower_id in ?1 and rs.status in ?2 ", nativeQuery = true)
    BigDecimal aggregatePayByIdAndStatuses(List<Long> ids, List<String> status);

//    @Query(value = "select sum(repaymentAmountExpected) total from RepaymentSchedule as rs " +
//            "join Loans as l on l.id = rs.loan_id" +
//            "WHERE is2.supplier_id = ?1 and is2.quantity_sold > 0 " +
//            "group by is2.sku_id "+
//            "order by quantitySold desc limit 10", nativeQuery = true)

    @Query(value = "SELECT " +
            " sum(rs.repayment_amount_expected) as total" +
            " from repayment_schedule rs join loans l on l.id = rs.loan_id" +
            " where l.lender_id in ?1 and rs.status in ?2 " , nativeQuery = true)
    BigDecimal aggregateReceiveByIdAndStatuses(List<Long> ids, List<String> status);

    List<RepaymentSchedule> findByLoanId(Long loanId);

    Optional<RepaymentSchedule> findByCashFreeMerchantTrxId(String cashFreeMerchantTrxId);

    Optional<RepaymentSchedule> findByDecentroPresentationId(String decentroPresentationId);

    Optional<RepaymentSchedule> findByDecentroReferenceId(String decentroReferenceId);


    @Query("from RepaymentSchedule rs where rs.loanId = :loanId")
    public Page<RepaymentSchedule> findByLoanId(@Param("loanId") Long loanId, Pageable pageable);

    // ✅ Fetch the latest entry by loanId and status
    @Query("SELECT rs FROM RepaymentSchedule rs " +
            "WHERE rs.loanId = :loanId AND rs.status = :status " +
            "ORDER BY rs.updatedDateExpected DESC")
    List<RepaymentSchedule> findLatestByLoanIdAndStatus(Long loanId, String status, Pageable pageable);

    @Query("SELECT rs FROM RepaymentSchedule rs " +
                  "WHERE rs.loanId = :loanId AND rs.status in :statuses " +
                  "ORDER BY rs.updatedDateExpected DESC")
    List<RepaymentSchedule> findByLoanIdAndStatusIn(Long loanId,
                                                     @Param("statuses") List<String> statuses, Pageable pageable);

    @Query("SELECT rs FROM RepaymentSchedule rs " +
           "WHERE rs.loanId = :loanId AND rs.status IN ('ACTIVE', 'INITIATED', 'FAILED', 'PAUSED') " +
           "AND rs.updatedDateExpected >= :today " +
           "ORDER BY rs.updatedDateExpected ASC")
    List<RepaymentSchedule> findNearestActiveSchedule(@Param("loanId") Long loanId, 
                                                      @Param("today") LocalDate today, 
                                                      Pageable pageable);

    @Query("SELECT rs FROM RepaymentSchedule rs WHERE rs.loanId = :loanId AND rs.status = :status")
    List<RepaymentSchedule> findByLoanIdAndStatus(@Param("loanId") Long loanId, @Param("status") String status);

    /**
     * Optimized query for monthly borrower report scheduler
     * Filters at database level to avoid loading all 60,000+ records into memory
     *
     * Filters:
     * - status IN ('PAID', 'SETTLED')
     * - updatedDateExpected between start and end date
     * - Excludes token payments (isTokenPayment = true)
     * - Excludes cash payments (remarks = 'PAID_BY_CASH')
     */
    @Query("SELECT rs FROM RepaymentSchedule rs " +
           "WHERE rs.status IN ('PAID', 'SETTLED') " +
           "AND rs.repaymentDatePaid >= :startDate " +
           "AND rs.repaymentDatePaid <= :endDate " +
           "AND (rs.isTokenPayment IS NULL OR rs.isTokenPayment = false) " +
           "AND (rs.remarks IS NULL OR rs.remarks != 'PAID_BY_CASH')")
    List<RepaymentSchedule> findPaidSchedulesForMonthlyReport(
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

}