package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.InstallmentDiscount;
import com.tapup.user_bff.model.RepaymentSchedule;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InstallmentDiscountRepository extends PagingAndSortingRepository<InstallmentDiscount, Long>, CrudRepository<InstallmentDiscount, Long> {

    List<InstallmentDiscount> findByLoanId(Long loanId);

}
