package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LenderInvoicePrompt;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LenderInvoicePromptRepository extends PagingAndSortingRepository<LenderInvoicePrompt, Long>, CrudRepository<LenderInvoicePrompt, Long> {

    Optional<LenderInvoicePrompt> findByLenderId(Long lenderId);

}