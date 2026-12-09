package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LenderInvoice;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LenderInvoiceRepository extends PagingAndSortingRepository<LenderInvoice, Long>, CrudRepository<LenderInvoice, Long> {

    Optional<LenderInvoice> findByLoanId(Long loanId);
    
    List<LenderInvoice> findByBorrowerBusinessName(String borrowerBusinessName);
    
    List<LenderInvoice> findByLenderIdAndInvoiceNumber(Long lenderId, String invoiceNumber);
    
    List<LenderInvoice> findByLenderIdAndInvoiceNumberAndLoanIdIsNotNull(Long lenderId, String invoiceNumber);

}