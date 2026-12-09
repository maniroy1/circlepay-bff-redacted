package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.CollectionLedger;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CollectionLedgerRepository extends JpaRepository<CollectionLedger, Long> {

    @Query("SELECT cl FROM CollectionLedger cl WHERE " +
           "(:collectionRetailerDetailId IS NULL OR cl.collectionRetailerDetailId = :collectionRetailerDetailId) AND " +
           "(:agentId IS NULL OR cl.agentId = :agentId) " +
           "ORDER BY cl.createdAt DESC")
    Page<CollectionLedger> findByFilters(
            @Param("collectionRetailerDetailId") Long collectionRetailerDetailId,
            @Param("agentId") Long agentId,
            Pageable pageable);

}