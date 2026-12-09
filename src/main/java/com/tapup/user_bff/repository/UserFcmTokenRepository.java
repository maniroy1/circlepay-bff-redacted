package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserFcmToken;
import com.tapup.user_bff.model.UserQrMapping;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserFcmTokenRepository extends PagingAndSortingRepository<UserFcmToken, Long>, CrudRepository<UserFcmToken, Long> {

    Optional<UserFcmToken> findByDeviceId(String deviceId);
    Optional<UserFcmToken> findByDeviceIdAndUserId(String deviceId, Long userId);

    @Query("SELECT u FROM UserFcmToken u WHERE u.userId = :userId AND u.updatedAt >= :threeMonthsAgo")
    List<UserFcmToken> findByUserIdAndCreatedAtAfter(@Param("userId") Long userId, @Param("threeMonthsAgo") Date threeMonthsAgo);

}
