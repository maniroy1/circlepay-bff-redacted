package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.service.H3Service;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.h3-nightly-reset.enabled", havingValue = "true", matchIfMissing = false)
public class H3NightlyResetScheduler {

    private final H3Service h3Service;
    private final EmailService emailService;

    @Autowired
    public H3NightlyResetScheduler(H3Service h3Service, EmailService emailService) {
        this.h3Service = h3Service;
        this.emailService = emailService;
    }

    /**
     * Runs every night at 12:00 AM IST
     * Clears all H3 data for fresh daily indexing
     */
    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Kolkata")
    public void resetH3Data() {
        log.info("H3 Nightly Reset Scheduler started...");

        try {
            Map<String, Integer> result = h3Service.clearAllH3Data();

            log.info("H3 Nightly Reset completed - retailers cleared: {}, verified zones deleted: {}",
                    result.get("retailersCleared"),
                    result.get("verifiedZonesDeleted"));

        } catch (Exception ex) {
            log.error("Error in H3 Nightly Reset Scheduler: {}", ex.getMessage(), ex);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "H3 Nightly Reset Scheduler Error",
                    ex,
                    "production-server-1",
                    "Production",
                    "H3NightlyResetScheduler"
            );
        }

        log.info("H3 Nightly Reset Scheduler completed.");
    }

}