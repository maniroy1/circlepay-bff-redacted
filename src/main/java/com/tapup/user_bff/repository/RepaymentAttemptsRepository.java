package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.RepaymentAttempts;
import com.tapup.user_bff.model.RepaymentSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RepaymentAttemptsRepository extends PagingAndSortingRepository<RepaymentAttempts, Long>, CrudRepository<RepaymentAttempts, Long> {

    Optional<RepaymentAttempts> findByLoanIdAndStatus(Long loanId, String status);

    List<RepaymentAttempts> findByLoanId(Long loanId);

    Optional<RepaymentAttempts> findByPaymentId(String paymentId);

    Optional<RepaymentAttempts> findByDecentroPresentationId(String decentroPresentationId);

    Optional<RepaymentAttempts> findByDecentroReferenceId(String decentroReferenceId);


    @Query("from RepaymentAttempts ra where DATE(ra.scheduledOn) = :scheduledOn and ra.status = :status and ra.decentroPresentationTime < :decentroPresentationTime and ra.partner = :partner")
    public Page<RepaymentAttempts> findByStatusAndScheduledOnAndPartner(@Param("scheduledOn") LocalDate scheduledOn, @Param("decentroPresentationTime") LocalDateTime decentroPresentationTime,
                                                              @Param("status") String status, @Param("partner") String partner, Pageable pageable);

    /**
     * Find repayment attempt by repayment schedule ID
     * @param repaymentScheduleId the repayment schedule ID
     * @return Optional containing the repayment attempt if found
     */
    List<RepaymentAttempts> findByRepaymentScheduleId(Long repaymentScheduleId);

    /**
     * Find all repayment attempts by repayment schedule ID and status
     * @param repaymentScheduleId the repayment schedule ID
     * @param status the status
     * @return List of repayment attempts with the specified status
     */
    List<RepaymentAttempts> findByRepaymentScheduleIdAndStatus(Long repaymentScheduleId, String status);

    /**
     * Find all repayment attempts by status with pagination
     * @param status the status
     * @param pageable pagination information
     * @return Page of repayment attempts with the specified status
     */
    Page<RepaymentAttempts> findByStatus(String status, Pageable pageable);

}