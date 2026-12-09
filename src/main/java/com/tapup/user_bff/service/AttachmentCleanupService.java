package com.tapup.user_bff.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;

@Slf4j
@Component
public class AttachmentCleanupService {

    @Value("${attachments.base.path}")
    private String attachmentsBasePath;

    public void cleanupAttachments() {
        try {
            Path attachmentsPath = Paths.get(attachmentsBasePath);
            if (Files.exists(attachmentsPath)) {
                log.info("Cleaning up attachments directory: {}", attachmentsPath);
                
                // Delete all files and directories
                Files.walk(attachmentsPath)
                    .sorted(Comparator.reverseOrder()) // Delete files before directories
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                            log.info("Deleted: {}", path);
                        } catch (IOException e) {
                            log.error("Error deleting: {}", path, e);
                        }
                    });
                
                log.info("Attachments cleanup completed");
            } else {
                log.info("Attachments directory does not exist: {}", attachmentsPath);
            }
        } catch (IOException e) {
            log.error("Error during attachments cleanup", e);
        }
    }
} 