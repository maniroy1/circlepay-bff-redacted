package com.tapup.user_bff.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.RejectedExecutionException;

@Configuration
@EnableAsync
@Slf4j
public class AsyncConfig {

    @Bean(name = "gmailTaskExecutor")
    public Executor gmailTaskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        
        // Adjust pool sizes based on your 4GB memory
        executor.setCorePoolSize(10);           // Increased core pool
        executor.setMaxPoolSize(20);            // Increased max pool
        executor.setQueueCapacity(200);         // Increased queue size
        executor.setThreadNamePrefix("GmailTask-");
        
        // Custom rejection handler that logs and returns error response
        executor.setRejectedExecutionHandler((r, e) -> {
            log.error("Task rejected, thread pool is saturated. Active: {}, Queue: {}, Max: {}", 
                e.getActiveCount(), 
                e.getQueue().size(),
                e.getMaximumPoolSize());
            throw new RejectedExecutionException("Server is busy processing requests. Please try again later.");
        });
        
        // Monitor thread pool
        executor.setTaskDecorator(runnable -> {
            return () -> {
                long startTime = System.currentTimeMillis();
                try {
                    runnable.run();
                } finally {
                    long executionTime = System.currentTimeMillis() - startTime;
                    log.debug("Task completed in {} ms", executionTime);
                }
            };
        });
        
        executor.initialize();
        
        // Log initial configuration
        log.info("Gmail Task Executor initialized with corePoolSize: {}, maxPoolSize: {}, queueCapacity: {}", 
            executor.getCorePoolSize(),
            executor.getMaxPoolSize(),
            executor.getQueueCapacity());
            
        return executor;
    }
} 