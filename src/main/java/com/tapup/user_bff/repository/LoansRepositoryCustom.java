package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.Loans;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface LoansRepositoryCustom {
    Page<Loans> findLoansByUserIdsAndStatusesWithSearchCriteria(
            List<Long> userIds, 
            List<String> statuses, 
            String searchValue,
            LocalDate setupStartDate,
            LocalDate setupEndDate,
            LocalDate dueStartDate,
            LocalDate dueEndDate,
            Boolean filterByApproval,
            Pageable pageable,
            Boolean dashboard
    );
}