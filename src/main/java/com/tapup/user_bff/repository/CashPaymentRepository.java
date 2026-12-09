package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.CashPayment;
import com.tapup.user_bff.model.Loans;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CashPaymentRepository extends PagingAndSortingRepository<CashPayment, Long>, CrudRepository<CashPayment, Long> {

}