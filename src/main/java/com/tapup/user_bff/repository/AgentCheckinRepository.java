package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.AgentCheckin;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AgentCheckinRepository extends JpaRepository<AgentCheckin, Long> {

    Page<AgentCheckin> findByAgentIdOrderByCreatedAtDesc(Long agentId, Pageable pageable);

    Page<AgentCheckin> findByAgentIdAndCollectionRetailerDetailIdOrderByCreatedAtDesc(Long agentId, Long collectionRetailerDetailId, Pageable pageable);

}