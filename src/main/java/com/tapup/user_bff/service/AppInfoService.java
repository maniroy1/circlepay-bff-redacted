package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.model.AppInfo;
import com.tapup.user_bff.repository.AppInfoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Service
@Slf4j
public class AppInfoService {

    private final AppInfoRepository appInfoRepository;

    @Autowired
    public AppInfoService(AppInfoRepository appInfoRepository) {
        this.appInfoRepository = appInfoRepository;
    }

    @Transactional
    public AppInfo addAppInfo(String appVersion, String appVersionCode, String osType) throws ApplicationException {
        if (!StringUtils.hasText(appVersion)) {
            throw new ApplicationException("App version cannot be empty", HttpStatus.BAD_REQUEST);
        }

        if (!StringUtils.hasText(appVersionCode)) {
            throw new ApplicationException("App version code cannot be empty", HttpStatus.BAD_REQUEST);
        }

        if (!StringUtils.hasText(osType)) {
            throw new ApplicationException("OS type cannot be empty", HttpStatus.BAD_REQUEST);
        }

        // Validate osType
        if (!osType.equalsIgnoreCase("ANDROID")
                && !osType.equalsIgnoreCase("IOS")
                && !osType.equalsIgnoreCase("AGENT_ANDROID")
                && !osType.equalsIgnoreCase("AGENT_IOS")) {
            throw new ApplicationException("OS type must be ANDROID or IOS or AGENT_ANDROID or AGENT_IOS", HttpStatus.BAD_REQUEST);
        }

        String normalizedOsType = osType.toUpperCase();

        // Check if version already exists for this OS type
//        if (appInfoRepository.existsByAppVersionAndOsType(appVersion, normalizedOsType)) {
//            throw new ApplicationException("App version " + appVersion + " already exists for " + normalizedOsType, HttpStatus.CONFLICT);
//        }

        // Deactivate all existing app info entries for this OS type
        appInfoRepository.deactivateAllAppInfoByOsType(normalizedOsType);

        // Create new app info with active = true
        AppInfo appInfo = AppInfo.builder()
                .appVersion(appVersion)
                .appVersionCode(appVersionCode)
                .osType(normalizedOsType)
                .active(true)
                .build();

        AppInfo savedAppInfo = appInfoRepository.save(appInfo);
        log.info("Created new AppInfo with version: {} code: {} for OS: {} and set as active", appVersion, appVersionCode, normalizedOsType);

        return savedAppInfo;
    }

    public AppInfo getActiveAppInfo(String osType) throws ApplicationException {
        if (!StringUtils.hasText(osType)) {
            throw new ApplicationException("OS type cannot be empty", HttpStatus.BAD_REQUEST);
        }

        // Validate osType
        if (!osType.equalsIgnoreCase("ANDROID")
                && !osType.equalsIgnoreCase("IOS")
                && !osType.equalsIgnoreCase("AGENT_ANDROID")
                && !osType.equalsIgnoreCase("AGENT_IOS")) {
            throw new ApplicationException("OS type must be ANDROID or IOS", HttpStatus.BAD_REQUEST);
        }

        String normalizedOsType = osType.toUpperCase();
        Optional<AppInfo> activeAppInfo = appInfoRepository.findByActiveTrueAndOsType(normalizedOsType);
        
        if (!activeAppInfo.isPresent()) {
            throw new ApplicationException("No active app info found for " + normalizedOsType, HttpStatus.NOT_FOUND);
        }

        return activeAppInfo.get();
    }

    public Optional<AppInfo> findByAppVersionAndOsType(String appVersion, String osType) {
        return appInfoRepository.findByAppVersionAndOsType(appVersion, osType);
    }

    public AppInfo save(AppInfo appInfo) {
        return appInfoRepository.save(appInfo);
    }
}