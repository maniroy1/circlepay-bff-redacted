package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.LoansStages;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LoansStagesRepository extends PagingAndSortingRepository<LoansStages, Long>, CrudRepository<LoansStages, Long> {
}
