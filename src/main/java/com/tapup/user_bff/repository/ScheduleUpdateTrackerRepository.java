package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.ScheduleUpdateTracker;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScheduleUpdateTrackerRepository extends PagingAndSortingRepository<ScheduleUpdateTracker, Long>, CrudRepository<ScheduleUpdateTracker, Long> {

    /**
     * Find all update history for a specific repayment schedule
     */
    List<ScheduleUpdateTracker> findByRepaymentScheduleIdOrderByCreatedAtDesc(Long repaymentScheduleId);

    /**
     * Find all update history for a specific loan
     */
    List<ScheduleUpdateTracker> findByLoanIdOrderByCreatedAtDesc(Long loanId);

    /**
     * Find all updates done by a specific user
     */
    List<ScheduleUpdateTracker> findByActorIdOrderByCreatedAtDesc(Long actorId);

    /**
     * Find updates for a repayment schedule done by a specific user
     */
    @Query("SELECT sut FROM ScheduleUpdateTracker sut WHERE sut.repaymentScheduleId = :repaymentScheduleId AND sut.actorId = :actorId ORDER BY sut.createdAt DESC")
    List<ScheduleUpdateTracker> findByRepaymentScheduleIdAndActorId(@Param("repaymentScheduleId") Long repaymentScheduleId, @Param("actorId") Long actorId);
}