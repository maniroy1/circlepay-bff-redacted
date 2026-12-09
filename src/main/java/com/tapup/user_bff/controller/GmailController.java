package com.tapup.user_bff.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeTokenRequest;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.model.Message;
import com.tapup.user_bff.model.UserGmailToken;
import com.tapup.user_bff.service.GmailService;
import com.tapup.user_bff.utils.EmailService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.RejectedExecutionException;

@RestController
@RequestMapping("/api/v1/gmail")
@RequiredArgsConstructor
@Slf4j
public class GmailController {

    private final GmailService gmailService;
    private final EmailService emailService;
    
    // Configure thread pool based on system resources
    private final ExecutorService executorService = new ThreadPoolExecutor(
        5,                              // core pool size
        10,                            // maximum pool size
        60L,                           // keep alive time
        TimeUnit.SECONDS,              // time unit
        new LinkedBlockingQueue<>(100), // queue capacity
        new ThreadPoolExecutor.CallerRunsPolicy() // rejection policy
    );

    @PreDestroy
    public void cleanup() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(60, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    @Value("${gmail.client.id}")
    private String clientId;

    @Value("${gmail.client.secret}")
    private String clientSecret;

    @Value("${gmail.redirect.uri}")
    private String redirectUri;

    @Value("${base.url}")
    private String baseUrl;

    @Autowired
    private HttpSession session;

    // ✅ IN USE: Used for Gmail OAuth flow initiation
    @GetMapping("/integrate-email")
    public RedirectView initiateAuth(@RequestParam("userId") Long userId) {
        try {
            log.info("Initiating gmail action for userid : {}", userId);
            // Check if user already has valid tokens
//            Optional<UserGmailToken> existingToken = gmailService.getUserGmailToken(userId);
//            if (existingToken.isPresent()) {
//                // If token exists, directly redirect to fetch-electricity-bills
//                return new RedirectView(baseUrl + "/api/v1/gmail/fetch-electricity-bills?userId=" + userId);
//            }

            // If no valid token exists, proceed with OAuth flow
            String authUrl = String.format(
                "https://accounts.google.com/o/oauth2/v2/auth?" +
                "client_id=%s&" +
                "redirect_uri=%s&" +
                "response_type=code&" +
                "scope=https://www.googleapis.com/auth/gmail.readonly&" +
                "state=%d&" +
                "access_type=offline&" +
                "prompt=consent",
                    clientId,
                redirectUri,
                userId
            );
            return new RedirectView(authUrl);
        } catch (Exception e) {
            log.error("Error initiating auth for user: {}", userId, e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Gmail OAuth Initiation",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return new RedirectView(baseUrl + "/api/v1/gmail/error");
        }
    }

    // ✅ IN USE: Handles OAuth callback from Google
    @Hidden
    @GetMapping("/oauth2/callback")
    public ResponseEntity<Map<String, String>> handleOAuthCallback(
            @RequestParam("code") String code,
            @RequestParam("state") String state) throws IOException {
        try {
            // Exchange code for tokens
            GoogleTokenResponse tokenResponse = new GoogleAuthorizationCodeTokenRequest(
                    new NetHttpTransport(),
                    GsonFactory.getDefaultInstance(),
                    clientId,
                    clientSecret,
                    code,
                    redirectUri
            ).execute();

            // Extract user ID from state parameter
            Long userId = Long.parseLong(state);

            // Get user's email from Gmail API
            String userEmail = gmailService.getUserEmail(tokenResponse.getAccessToken());

            // Save tokens
            gmailService.saveGmailToken(
                userId,
                tokenResponse.getAccessToken(),
                tokenResponse.getRefreshToken(),
                tokenResponse.getTokenType(),
                tokenResponse.getExpiresInSeconds(),
                tokenResponse.getScope(),
                userEmail
            );

            // Process emails asynchronously
            try {
                processEmailsAsync(userId);
                
                // Return immediate success response
                Map<String, String> response = new HashMap<>();
                response.put("status", "success");
                response.put("message", "Gmail connected successfully. Processing your bills in the background.");
                return ResponseEntity.ok(response);
            } catch (RejectedExecutionException e) {
                log.warn("Server busy, task rejected for user: {}", userId);
                Map<String, String> response = new HashMap<>();
                response.put("status", "success");
                response.put("message", "Gmail connected successfully. Bills will be processed when server load reduces.");
                return ResponseEntity.ok(response);
            }

        } catch (Exception e) {
            log.error("Error handling OAuth callback", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Gmail OAuth Callback",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("status", "error");
            errorResponse.put("message", "Failed to connect Gmail account");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @Async("gmailTaskExecutor")
    public void processEmailsAsync(Long userId) {
        try {
            log.info("Starting background email processing for user: {}", userId);
            Map<String, String> bills = gmailService.getElectricityBills(userId, 1);
            log.info("Completed background email processing for user: {}", userId);
        } catch (Exception e) {
            log.error("Error in background email processing for user: {}", userId, e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Process Gmail Bills Async",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
        }
    }

    // ❌ NOT IN USE: Test endpoint for fetching emails
    @Hidden
    @GetMapping("/test-emails")
    public ResponseEntity<List<Message>> testEmails() {
        try {
            // Using 1 as test user ID
            List<Message> messages = gmailService.getEmails(1L, 1);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error fetching test emails", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Test Gmail Emails",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return ResponseEntity.internalServerError().build();
        }
    }

    // ✅ IN USE: Main endpoint for fetching electricity bills
    @Hidden
    @GetMapping("/fetch-electricity-bills")
    public ResponseEntity<Map<String, String>> testElectricityBills(@RequestParam Long userId) {
        try {
            Map<String, String> messages = gmailService.getElectricityBills(userId, 1);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error fetching test electricity bills", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Fetch Gmail Bills",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return ResponseEntity.internalServerError().build();
        }
    }

    // ❌ NOT IN USE: Alternative token saving endpoint
    @Hidden
    @PostMapping("/token")
    public ResponseEntity<Void> saveGmailToken(
            @RequestParam Long userId,
            @RequestBody Map<String, String> tokenData) {
        try {
            gmailService.saveGmailToken(
                userId,
                tokenData.get("access_token"),
                tokenData.get("refresh_token"),
                tokenData.get("token_type"),
                Long.parseLong(tokenData.get("expires_in")),
                tokenData.get("scope"),
                tokenData.get("email")
            );
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error saving Gmail token", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Save Gmail Token",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return ResponseEntity.internalServerError().build();
        }
    }

    // ❌ NOT IN USE: General email fetching endpoint
    @Hidden
    @GetMapping("/emails")
    public List<Message> getEmails(@RequestParam(defaultValue = "10") int maxResults) throws IOException, GeneralSecurityException {
        return gmailService.getEmails(1L, maxResults);
    }

    // ❌ NOT IN USE: Attachment download endpoint
    @Hidden
    @GetMapping("/emails/{messageId}/attachments/{attachmentId}")
    public ResponseEntity<byte[]> getAttachment(
            @PathVariable String messageId,
            @PathVariable String attachmentId) throws IOException, GeneralSecurityException {
        
        byte[] attachmentData = gmailService.getAttachment(1L, messageId, attachmentId);
        
        // Create headers
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "file");
        
        return new ResponseEntity<>(attachmentData, headers, HttpStatus.OK);
    }

    // ❌ NOT IN USE: Alternative electricity bills endpoint
    @Hidden
    @GetMapping("/emails/electricity-bills")
    public ResponseEntity<Map<String, String>> getElectricityBills(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") int maxResults) {
        try {
            Map<String, String> messages = gmailService.getElectricityBills(userId, maxResults);
            return ResponseEntity.ok(messages);
        } catch (IOException | GeneralSecurityException e) {
            log.error("Error fetching electricity bills", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Electricity Bills",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return ResponseEntity.internalServerError().build();
        }
    }

    // ❌ NOT IN USE: Email search endpoint
    @Hidden
    @GetMapping("/emails/search")
    public ResponseEntity<List<Message>> searchEmails(
            @RequestParam Long userId,
            @RequestParam String query,
            @RequestParam(defaultValue = "1") int maxResults) {
        try {
            List<Message> messages = gmailService.searchEmails(userId, query, maxResults);
            return ResponseEntity.ok(messages);
        } catch (IOException | GeneralSecurityException e) {
            log.error("Error searching emails", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Search Gmail Emails",
                e,
                "production-server-1",
                "Production",
                "GmailController"
            );
            return ResponseEntity.internalServerError().build();
        }
    }
} 