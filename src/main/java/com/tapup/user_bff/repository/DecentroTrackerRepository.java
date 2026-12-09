package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.DecentroTracker;
import com.tapup.user_bff.model.RepaymentAttempts;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DecentroTrackerRepository extends PagingAndSortingRepository<DecentroTracker, Long>, CrudRepository<DecentroTracker, Long> {
    
    Optional<DecentroTracker> findByDecentroActionAndReferenceIdAndStatus(String decentroAction, String referenceId, String status);
    Optional<DecentroTracker> findByReferenceIdAndDecentroAction(String referenceId, String decentroAction);
}
