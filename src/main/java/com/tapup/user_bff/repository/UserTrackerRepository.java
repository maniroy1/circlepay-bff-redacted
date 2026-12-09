package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserTracker;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserTrackerRepository extends PagingAndSortingRepository<UserTracker, Long>, CrudRepository<UserTracker, Long> {

    /**
     * Find all user tracker entries by user ID
     * @param userId the user ID
     * @return List of user tracker entries
     */
    @Query("SELECT ut FROM UserTracker ut WHERE ut.userId = :userId ORDER BY ut.createdAt DESC")
    List<UserTracker> findByUserId(@Param("userId") Long userId);

    /**
     * Find all user tracker entries by user ID and URL
     * @param userId the user ID
     * @param url the URL
     * @return List of user tracker entries
     */
    @Query("SELECT ut FROM UserTracker ut WHERE ut.userId = :userId AND ut.url = :url ORDER BY ut.createdAt DESC")
    List<UserTracker> findByUserIdAndUrl(@Param("userId") Long userId, @Param("url") String url);

    /**
     * Find the latest user tracker entry by user ID
     * @param userId the user ID
     * @return Latest user tracker entry
     */
    @Query("SELECT ut FROM UserTracker ut WHERE ut.userId = :userId ORDER BY ut.createdAt DESC LIMIT 1")
    UserTracker findLatestByUserId(@Param("userId") Long userId);

    /**
     * Count total tracker entries by user ID
     * @param userId the user ID
     * @return Count of tracker entries
     */
    @Query("SELECT COUNT(ut) FROM UserTracker ut WHERE ut.userId = :userId")
    Long countByUserId(@Param("userId") Long userId);

    /**
     * Find last 10 user tracker entries by user ID ordered by created date descending
     * @param userId the user ID
     * @return List of last 10 user tracker entries
     */
    @Query("SELECT ut FROM UserTracker ut WHERE ut.userId = :userId ORDER BY ut.createdAt DESC LIMIT 10")
    List<UserTracker> findTop10ByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);
}