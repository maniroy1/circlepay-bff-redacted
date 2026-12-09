package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.CollectionData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CollectionDataRepository extends JpaRepository<CollectionData, Long> {

    List<CollectionData> findByCollectionRetailerDetailId(Long collectionRetailerDetailId);

    Optional<CollectionData> findByBillNoAndCollectionRetailerDetailIdAndCollectionDate(
            String billNo, Long collectionRetailerDetailId, LocalDate collectionDate);

    @Query("SELECT cd FROM CollectionData cd " +
           "JOIN CollectionRetailerDetail crd ON cd.collectionRetailerDetailId = crd.id " +
           "WHERE cd.billNo LIKE CONCAT('%', :billNo) AND crd.lenderId = :lenderId AND cd.collectionDate = :collectionDate")
    Optional<CollectionData> findByBillNoLikeAndLenderIdAndCollectionDate(@Param("billNo") String billNo, @Param("lenderId") Long lenderId, @Param("collectionDate") LocalDate collectionDate);

    @Query("SELECT DISTINCT cd.lenderId FROM CollectionData cd WHERE cd.collectionDate = :collectionDate")
    List<Long> findDistinctLenderIdsByCollectionDate(@Param("collectionDate") LocalDate collectionDate);

    List<CollectionData> findByCollectionRetailerDetailIdInAndCollectionDate(
            List<Long> collectionRetailerDetailIds,
            LocalDate collectionDate);

}