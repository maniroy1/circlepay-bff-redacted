package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.CollectionRetailerDetail;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CollectionRetailerDetailRepository extends JpaRepository<CollectionRetailerDetail, Long> {

    Optional<CollectionRetailerDetail> findByBorrowerBusinessName(String borrowerBusinessName);

    Optional<CollectionRetailerDetail> findByBorrowerBusinessNameAndLenderId(String borrowerBusinessName, Long lenderId);

    @Query("SELECT DISTINCT crd FROM CollectionRetailerDetail crd " +
           "JOIN CollectionData cd ON cd.collectionRetailerDetailId = crd.id " +
           "WHERE cd.collectionDate = :collectionDate")
    Page<CollectionRetailerDetail> findRetailersWithCollectionsByDate(
            @Param("collectionDate") LocalDate collectionDate,
            Pageable pageable);

    @Query("SELECT DISTINCT crd FROM CollectionRetailerDetail crd " +
           "JOIN CollectionData cd ON cd.collectionRetailerDetailId = crd.id " +
           "WHERE cd.collectionDate = :collectionDate")
    List<CollectionRetailerDetail> findAllRetailersWithCollectionsByDate(
            @Param("collectionDate") LocalDate collectionDate);

    @Query("SELECT DISTINCT crd FROM CollectionRetailerDetail crd " +
           "JOIN CollectionData cd ON cd.collectionRetailerDetailId = crd.id " +
           "WHERE cd.collectionDate = :collectionDate " +
           "AND (:isCompleted IS NULL OR crd.completed = :isCompleted)")
    List<CollectionRetailerDetail> findAllRetailersWithCollectionsByDateAndCompleted(
            @Param("collectionDate") LocalDate collectionDate,
            @Param("isCompleted") Boolean isCompleted);

    List<CollectionRetailerDetail> findByLenderId(Long lenderId);

    @Modifying
    @Query("UPDATE CollectionRetailerDetail crd SET crd.h3CellId = NULL WHERE crd.h3CellId IS NOT NULL")
    int clearAllH3Data();

}