package com.tapup.user_bff.config;

import com.tapup.user_bff.service.AttachmentCleanupService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

@Configuration
@RequiredArgsConstructor
public class StartupConfig {

    private final AttachmentCleanupService attachmentCleanupService;

    @PostConstruct
    public void init() {
        attachmentCleanupService.cleanupAttachments();
    }
} 