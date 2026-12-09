package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.SupplierTransactionUpload;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupplierTransactionUploadRepository extends PagingAndSortingRepository<SupplierTransactionUpload, Long>, CrudRepository<SupplierTransactionUpload, Long> {

    List<SupplierTransactionUpload> findByLenderId(Long lenderId);

    List<SupplierTransactionUpload> findByUploadUserId(Long uploadUserId);

    @Query("SELECT s FROM SupplierTransactionUpload s WHERE s.lenderId = :lenderId ORDER BY s.createdAt DESC")
    Page<SupplierTransactionUpload> findByLenderIdOrderByCreatedAtDesc(@Param("lenderId") Long lenderId, Pageable pageable);

    @Query("SELECT s FROM SupplierTransactionUpload s WHERE s.uploadUserId = :uploadUserId ORDER BY s.createdAt DESC")
    Page<SupplierTransactionUpload> findByUploadUserIdOrderByCreatedAtDesc(@Param("uploadUserId") Long uploadUserId, Pageable pageable);
}