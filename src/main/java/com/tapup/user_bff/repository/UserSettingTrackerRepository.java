package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserSettingTracker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSettingTrackerRepository extends JpaRepository<UserSettingTracker, Long> {
    
    List<UserSettingTracker> findByUserSettingsId(Long userSettingsId);
    
    List<UserSettingTracker> findByActorId(Long actorId);
    
    @Query("SELECT ust FROM UserSettingTracker ust WHERE ust.userSettingsId = :userSettingsId ORDER BY ust.createdAt DESC")
    List<UserSettingTracker> findByUserSettingsIdOrderByCreatedAtDesc(@Param("userSettingsId") Long userSettingsId);
    
    @Query("SELECT ust FROM UserSettingTracker ust WHERE ust.actorId = :actorId ORDER BY ust.createdAt DESC")
    List<UserSettingTracker> findByActorIdOrderByCreatedAtDesc(@Param("actorId") Long actorId);
}