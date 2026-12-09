package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.Nach;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface NachRepository extends PagingAndSortingRepository<Nach, Long>, CrudRepository<Nach, Long> {

    @Query("select n " +
                    "from Nach n " +
                    "where n.userId = :id " +
                    "and n.status in :statuses")
    Page<Nach> findNachByIdAndStatuses(@Param("id") Long id, @Param("statuses") List<String> statuses, Pageable pageable);

    @Query("select n " +
                    "from Nach n " +
                    "where n.userId in :userIds " +
                    "and n.status in :statuses")
    Page<Nach> findNachByUserIdsAndStatuses(@Param("userIds") List<Long> userIds, @Param("statuses") List<String> statuses, Pageable pageable);

    Optional<Nach> findBySubRefId(Integer subRefId);

    Optional<Nach> findByKey(String key);

    @Query("from Nach n where n.status = :status")
    public Page<Nach> findByStatus(@Param("status") String status, Pageable pageable);

    @Query("SELECT DISTINCT n.userId FROM Nach n WHERE n.status = :status")
    Page<Long> findDistinctUserIdsByStatus(@Param("status") String status, Pageable pageable);

    Optional<Nach> findByUserIdAndStatus(Long userId, String status);

}