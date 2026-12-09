package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.AgentRemarks;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AgentRemarksRepository extends JpaRepository<AgentRemarks, Long> {

    List<AgentRemarks> findByCollectionRetailerDetailIdOrderByCreatedAtDesc(Long collectionRetailerDetailId);

    Page<AgentRemarks> findByCollectionRetailerDetailIdOrderByCreatedAtDesc(Long collectionRetailerDetailId, Pageable pageable);

}