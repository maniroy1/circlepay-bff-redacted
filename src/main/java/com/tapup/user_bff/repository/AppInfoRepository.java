package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.AppInfo;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public interface AppInfoRepository extends PagingAndSortingRepository<AppInfo, Long>, CrudRepository<AppInfo, Long> {

    Optional<AppInfo> findByAppVersionAndOsType(String appVersion, String osType);

    Optional<AppInfo> findByActiveTrueAndOsType(String osType);

    @Modifying
    @Transactional
    @Query("UPDATE AppInfo a SET a.active = false WHERE a.active = true AND a.osType = :osType")
    void deactivateAllAppInfoByOsType(@Param("osType") String osType);

    boolean existsByAppVersionAndOsType(String appVersion, String osType);
}