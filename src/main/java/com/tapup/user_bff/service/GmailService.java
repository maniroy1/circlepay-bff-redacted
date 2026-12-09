package com.tapup.user_bff.service;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.Message;
import com.google.api.services.gmail.model.MessagePart;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.UserCredentials;
import com.tapup.user_bff.config.GmailConfig;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserGmailToken;
import com.tapup.user_bff.repository.UserGmailTokenRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.model.UserBillHash;
import com.tapup.user_bff.repository.UserBillHashRepository;
import com.tapup.user_bff.service.S3Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.api.client.auth.oauth2.TokenRequest;
import com.google.api.client.auth.oauth2.TokenResponse;
import com.google.api.client.http.GenericUrl;
import com.google.auth.http.HttpCredentialsAdapter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
@Slf4j
public class GmailService {

    private final UserGmailTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final GmailConfig gmailConfig;
    private final BillParserService billParserService;
    private final UserBillHashRepository billHashRepository;
    private final S3Service s3Service;
    private final String clientId;
    private final String clientSecret;

    public GmailService(
            UserGmailTokenRepository tokenRepository,
            UserRepository userRepository,
            GmailConfig gmailConfig,
            BillParserService billParserService,
            UserBillHashRepository billHashRepository,
            S3Service s3Service,
            @Value("${gmail.client.id}") String clientId,
            @Value("${gmail.client.secret}") String clientSecret) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.gmailConfig = gmailConfig;
        this.billParserService = billParserService;
        this.billHashRepository = billHashRepository;
        this.s3Service = s3Service;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    private Gmail getGmailService(String accessToken, String refreshToken) throws GeneralSecurityException, IOException {
        // Create user credentials from access token
        UserCredentials credentials = UserCredentials.newBuilder()
            .setClientId(clientId)
            .setClientSecret(clientSecret)
            .setAccessToken(new AccessToken(accessToken, null))
            .setRefreshToken(refreshToken)
            .build();

        // Create Gmail service with credentials
        return new Gmail.Builder(
            GoogleNetHttpTransport.newTrustedTransport(),
            GsonFactory.getDefaultInstance(),
            new HttpCredentialsAdapter(credentials))
            .setApplicationName("backend-app")
            .build();
    }

    private String refreshAccessToken(String refreshToken) throws IOException {
        try {
            // Create user credentials from refresh token
            UserCredentials credentials = UserCredentials.newBuilder()
                .setClientId(clientId)
                .setClientSecret(clientSecret)
                .setRefreshToken(refreshToken)
                .setAccessToken(new AccessToken("dummy", null)) // Required field
                .build();

            // Refresh the credentials
            credentials.refresh();
            
            // Get the new access token
            return credentials.getAccessToken().getTokenValue();
        } catch (Exception e) {
            log.error("Error refreshing access token", e);
            throw new RuntimeException("Failed to refresh access token", e);
        }
    }

    private Gmail getGmailServiceWithRefresh(Long userId) throws GeneralSecurityException, IOException {
        log.info("getGmailServiceWithRefresh userId : {}", userId);

        UserGmailToken token = null;


        try {

             token = tokenRepository.findByUserId(userId)
                    .orElseThrow(() -> new RuntimeException("Gmail token not found for user"));

            // First try with current access token
            return getGmailService(token.getAccessToken(), token.getRefreshToken());
        } catch (Exception e) {
            log.info("Access token expired, refreshing...");
            try {
                // If access token is expired, refresh it
                String newAccessToken = refreshAccessToken(token.getRefreshToken());
                
                // Update the token in database
                token.setAccessToken(newAccessToken);
                tokenRepository.save(token);
                
                // Try again with new access token
                return getGmailService(newAccessToken, token.getRefreshToken());
            } catch (Exception refreshEx) {
                log.error("Failed to refresh Gmail token for user {}: {}", userId, refreshEx.getMessage());
                // Delete the invalid token from database
                tokenRepository.delete(token);
                
                // Update user's Gmail authorization status
                userRepository.findById(userId).ifPresent(user -> {
                    user.setIsGmailAuthorized(false);
                    userRepository.save(user);
                });
                
                // Start new Gmail authentication flow
                log.info("Initiating new Gmail authentication flow for user {}", userId);
                String authUrl = gmailConfig.getAuthUrl(userId);
                throw new RuntimeException("Gmail authentication required. Please authenticate with Gmail using this URL: " + authUrl);
            }
        }
    }

    public List<Message> getEmails(Long userId, int maxResults) throws IOException, GeneralSecurityException {
        Gmail gmail = getGmailServiceWithRefresh(userId);
        List<Message> messages = new ArrayList<>();
        ListMessagesResponse response = gmail.users().messages().list("me")
                .setMaxResults((long) maxResults)
                .execute();

        if (response.getMessages() != null) {
            for (Message message : response.getMessages()) {
                Message fullMessage = gmail.users().messages().get("me", message.getId())
                        .setFormat("full")
                        .execute();
                messages.add(fullMessage);
            }
        }

        return messages;
    }

    public List<Message> searchEmails(Long userId, String query, int maxResults) throws IOException, GeneralSecurityException {
        Gmail gmail = getGmailServiceWithRefresh(userId);
        List<Message> messages = new ArrayList<>();
        ListMessagesResponse response = gmail.users().messages().list("me")
                .setQ(query)
                .setMaxResults((long) maxResults)
                .execute();

        if (response.getMessages() != null) {
            for (Message message : response.getMessages()) {
                Message fullMessage = gmail.users().messages().get("me", message.getId())
                        .setFormat("full")
                        .execute();
                messages.add(fullMessage);
            }
        }

        return messages;
    }

    public Map<String, String> getElectricityBills(Long userId, int maxResults) throws IOException, GeneralSecurityException {
        // Calculate date 3 months ago
        LocalDate threeMonthsAgo = LocalDate.now().minusMonths(3);
        String formattedDate = threeMonthsAgo.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        
        // Common electricity bill related search terms with dynamic date
        String query = String.format(
            "subject:(electricity bill OR power bill OR utility bill OR Wi-Fi) " +
            "OR from:(electricity@ OR power@ OR utility@ OR billing@ OR ebill@) " +
            "after:%s",
            formattedDate
        );

        try {
            Gmail gmail = getGmailServiceWithRefresh(userId);
            List<Message> messages = new ArrayList<>();
            Map<String, Message> uniqueSenderMessages = new HashMap<>();
            
            // First, get all messages
            ListMessagesResponse response = gmail.users().messages().list("me")
                    .setQ(query)
                    .setMaxResults(100L) // Get more messages to find unique senders
                    .execute();

            if (response.getMessages() != null) {
                for (Message message : response.getMessages()) {
                    Message fullMessage = gmail.users().messages().get("me", message.getId())
                            .setFormat("full")
                            .execute();
                    
                    // Get the sender's email and subject
                    String sender = fullMessage.getPayload().getHeaders().stream()
                            .filter(header -> header.getName().equalsIgnoreCase("From"))
                            .findFirst()
                            .map(header -> header.getValue())
                            .orElse("");

                    String subject = fullMessage.getPayload().getHeaders().stream()
                            .filter(header -> header.getName().equalsIgnoreCase("Subject"))
                            .findFirst()
                            .map(header -> header.getValue())
                            .orElse("");

                    log.info("Processing email - From: {}, Subject: {}", sender, subject);

                    // Only keep one message per sender
                    if (!uniqueSenderMessages.containsKey(sender)) {
                        uniqueSenderMessages.put(sender, fullMessage);
                        log.info("Keeping email from sender: {}", sender);
                    } else {
                        log.info("Skipping duplicate sender: {}", sender);
                    }
                }
            }

            // Process one bill from each unique sender
            Map<String, String> billValues = new HashMap<>();
            for (Message message : uniqueSenderMessages.values()) {
                log.info("Processing bill from message ID: {}", message.getId());
                Map<String, String> billInfo = saveAttachmentsToDisk(userId, message.getId());
                billValues.putAll(billInfo);
            }
            
            log.info("Total unique senders processed: {}", uniqueSenderMessages.size());
            return billValues;
        } catch (com.google.api.client.googleapis.json.GoogleJsonResponseException e) {
            if (e.getStatusCode() == 401) {
                log.error("Gmail authentication failed for user {}: {}", userId, e.getMessage());
                // Delete the invalid token
                tokenRepository.findByUserId(userId).ifPresent(token -> {
                    tokenRepository.delete(token);
                    log.info("Deleted invalid Gmail token for user {}", userId);
                });
                
                // Update user's Gmail authorization status
                userRepository.findById(userId).ifPresent(user -> {
                    user.setIsGmailAuthorized(false);
                    userRepository.save(user);
                    log.info("Updated Gmail authorization status to false for user {}", userId);
                });
                
                // Start new Gmail authentication flow
                String authUrl = gmailConfig.getAuthUrl(userId);
                throw new RuntimeException("Gmail authentication required. Please authenticate with Gmail using this URL: " + authUrl);
            }
            throw e;
        }
    }

    private String calculateHash(byte[] content) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content);
            return java.util.Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Error calculating hash", e);
        }
    }

    private Map<String, String> processBillAttachment(Long userId, byte[] attachmentData, String filename) {
        try {
            // Calculate hash of the content
            String contentHash = calculateHash(attachmentData);
            
            // Check if we've already processed this bill
            Optional<UserBillHash> existingBill = billHashRepository.findByContentHash(contentHash);
            if (existingBill.isPresent()) {
                log.info("Found existing bill with hash: {}", contentHash);
                // Return the cached parsed data
                return new ObjectMapper().readValue(existingBill.get().getParsedData(), 
                    new TypeReference<Map<String, String>>() {});
            }
            
            // If not found, process the bill
            String base64Content = java.util.Base64.getEncoder().encodeToString(attachmentData);
            Map<String, String> billInfo = billParserService.parseBill(base64Content, userId);
            
            // Upload to S3
            String s3Path = s3Service.uploadBill(userId, filename, attachmentData);
            
            // Create or update the bill hash record
            UserBillHash billHash = UserBillHash.builder()
                .userId(userId)
                .contentHash(contentHash)
                .s3Path(s3Path)
                .parsedData(new ObjectMapper().writeValueAsString(billInfo))
                .build();
            
            // Try to save, if it fails due to duplicate content_hash, update the existing record
            try {
                billHashRepository.save(billHash);
            } catch (Exception e) {
                log.warn("Duplicate content hash found, updating existing record");
                Optional<UserBillHash> existingRecord = billHashRepository.findByContentHash(contentHash);
                if (existingRecord.isPresent()) {
                    UserBillHash existing = existingRecord.get();
                    existing.setS3Path(s3Path);
                    existing.setParsedData(new ObjectMapper().writeValueAsString(billInfo));
                    billHashRepository.save(existing);
                }
            }
            
            return billInfo;
        } catch (Exception e) {
            log.error("Error processing bill: {}", filename, e);
            return Map.of();
        }
    }

    private Map<String, String> saveAttachmentsToDisk(Long userId, String messageId) throws IOException, GeneralSecurityException {
        Gmail gmail = getGmailServiceWithRefresh(userId);
        Message message = gmail.users().messages().get("me", messageId).setFormat("full").execute();
        
        if (message.getPayload() != null && message.getPayload().getParts() != null) {
            for (MessagePart part : message.getPayload().getParts()) {
                if (part.getFilename() != null && !part.getFilename().isEmpty()) {
                    String attachmentId = part.getBody().getAttachmentId();
                    if (attachmentId != null) {
                        byte[] attachmentData = getAttachment(userId, messageId, attachmentId);
                        return processBillAttachment(userId, attachmentData, part.getFilename());
                    }
                }
            }
        }
        return Map.of();
    }

    public Map<String, byte[]> getElectricityBillAttachments(Long userId, String messageId) throws IOException, GeneralSecurityException {
        Gmail gmail = getGmailServiceWithRefresh(userId);
        Message message = gmail.users().messages().get("me", messageId).setFormat("full").execute();
        
        Map<String, byte[]> attachments = new HashMap<>();
        
        if (message.getPayload() != null && message.getPayload().getParts() != null) {
            for (MessagePart part : message.getPayload().getParts()) {
                if (part.getFilename() != null && !part.getFilename().isEmpty()) {
                    String attachmentId = part.getBody().getAttachmentId();
                    if (attachmentId != null) {
                        byte[] attachmentData = getAttachment(userId, messageId, attachmentId);
                        attachments.put(part.getFilename(), attachmentData);
                    }
                }
            }
        }
        
        return attachments;
    }

    public void saveGmailToken(Long userId, String accessToken, String refreshToken, 
                             String tokenType, Long expiresIn, String scope, String email) {
        // Check if token already exists for this user
        Optional<UserGmailToken> existingToken = tokenRepository.findByUserId(userId);
        
        UserGmailToken token;
        if (existingToken.isPresent()) {
            // Update existing token
            token = existingToken.get();
            token.setAccessToken(accessToken);
            token.setRefreshToken(refreshToken);
            token.setTokenType(tokenType);
            token.setExpiresIn(expiresIn);
            token.setScope(scope);
            token.setEmail(email);
        } else {
            // Create new token
            token = UserGmailToken.builder()
                    .userId(userId)
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .tokenType(tokenType)
                    .expiresIn(expiresIn)
                    .scope(scope)
                    .email(email)
                    .build();
        }

        tokenRepository.save(token);

        // Update user's Gmail authorization status
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsGmailAuthorized(true);
            userRepository.save(user);
        });
    }

    public byte[] getAttachment(Long userId, String messageId, String attachmentId) throws IOException, GeneralSecurityException {
        Gmail gmail = getGmailServiceWithRefresh(userId);
        
        com.google.api.services.gmail.model.MessagePartBody attachment = gmail.users().messages().attachments()
                .get("me", messageId, attachmentId)
                .execute();
        
        // The attachment data is base64 encoded
        return java.util.Base64.getUrlDecoder().decode(attachment.getData());
    }

    public String getUserEmail(String accessToken) throws GeneralSecurityException, IOException {
        Gmail gmail = getGmailService(accessToken, "dummy");
        com.google.api.services.gmail.model.Profile profile = gmail.users().getProfile("me").execute();
        return profile.getEmailAddress();
    }

    public Optional<UserGmailToken> getUserGmailToken(Long userId) {
        Optional<UserGmailToken> tokenOpt = tokenRepository.findByUserId(userId);
        if (tokenOpt.isEmpty()) {
            return Optional.empty();
        }

        UserGmailToken token = tokenOpt.get();
        try {
            // First try with current access token
            getGmailService(token.getAccessToken(), token.getRefreshToken());
            return Optional.of(token);
        } catch (Exception e) {
            log.info("Access token expired or invalid, attempting to refresh...");
            try {
                // Try to refresh the token
                String newAccessToken = refreshAccessToken(token.getRefreshToken());
                
                // Update the token in database
                token.setAccessToken(newAccessToken);
                tokenRepository.save(token);
                
                return Optional.of(token);
            } catch (Exception refreshEx) {
                log.error("Failed to refresh token for user: {}", userId, refreshEx);
                return Optional.empty();
            }
        }
    }
} 