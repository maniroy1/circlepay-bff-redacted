package com.tapup.user_bff.service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.*;
import com.tapup.user_bff.model.UserFcmToken;
import com.tapup.user_bff.repository.UserFcmTokenRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class FirebaseNotificationService {

    private final UserFcmTokenRepository userFcmTokenRepository;

    @Autowired
    public FirebaseNotificationService(UserFcmTokenRepository userFcmTokenRepository) {
        this.userFcmTokenRepository = userFcmTokenRepository;
    }

    @PostConstruct
    public void initialize() {
        try {
            FileInputStream serviceAccount = new FileInputStream("src/main/resources/firebase/firebase.json");

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
            }
        } catch (IOException e) {
            throw new RuntimeException("Error initializing Firebase", e);
        }
    }

    public String sendNotification(String title, String body, String token) throws FirebaseMessagingException {
        try {
            Notification notification = Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build();

            Message message = Message.builder()
                    .setNotification(notification)
                    .setToken(token)
                    .build();

            return FirebaseMessaging.getInstance().send(message);
        } catch (Exception ex) {
            log.error("Error in sending push notification ", ex);
            throw ex;
        }
    }


    public void sendFcm(Long userId, String title, String body, String screen, Map<String, String> params) {
        try {
            // Skip processing if title contains "Dummy" - allows gradual updates
            if (title != null && title.contains("Dummy")) {
                log.debug("Skipping FCM notification with dummy title for user: {}", userId);
                return;
            }
            
            log.info("Sending FCM notifications to user: {}", userId);

            // Calculate date 3 months ago
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.MONTH, -3);
            Date threeMonthsAgo = calendar.getTime();

            // Fetch all FCM tokens for the user created in last 3 months
            List<UserFcmToken> fcmTokens = userFcmTokenRepository.findByUserIdAndCreatedAtAfter(userId, threeMonthsAgo);

            if (fcmTokens.isEmpty()) {
                log.warn("No FCM tokens found for user {} in the last 3 months", userId);
                return;
            }

            log.info("Found {} FCM tokens for user {} in the last 3 months", fcmTokens.size(), userId);

            // Send notification to each token
            for (UserFcmToken fcmToken : fcmTokens) {
                try {
                    String result = sendUpdatedNotification(title, body, fcmToken.getToken(), screen, params);
                    log.info("FCM notification sent successfully to device {} for user {}: {}", fcmToken.getDeviceId(), userId, result);
                } catch (FirebaseMessagingException e) {
                    log.error("Failed to send FCM notification to device {} for user {}: {}", fcmToken.getDeviceId(), userId, e.getMessage());
                    // Continue with other tokens even if one fails
                }
            }

        } catch (Exception e) {
            log.error("Error sending FCM notifications to user {}: {}", userId, e.getMessage(), e);
        }
    }

    public String sendUpdatedNotification(String title, String body, String token, String screen, Map<String, String> params) throws FirebaseMessagingException {
        try {
            Notification notification = Notification.builder()
                    .setTitle(title)
                    .setBody(body)
                    .build();
            Map<String, String> data = null;
            if(StringUtils.isNotEmpty(screen)) {
                data = new HashMap<>();
                data.put("screen", screen); // required by your app
                if (params != null) {
                    data.putAll(params); // e.g., transactionId, userId, etc.
                }
            }
            Message message = null;
            if(CollectionUtils.isEmpty(data)) {
                message = Message.builder()
                        .setNotification(notification)
                        .setToken(token)
                        .build();
            } else {
                message = Message.builder()
                        .setNotification(notification)
                        .setToken(token)
                        .putAllData(data)
                        .build();
            }

            return FirebaseMessaging.getInstance().send(message);
        } catch (Exception ex) {
            log.error("Error in sending push notification", ex);
            throw ex;
        }
    }



//    public BatchResponse sendMulticastNotification(String title, String body, List<String> tokens)
//            throws FirebaseMessagingException {
//        Notification notification = Notification.builder()
//                .setTitle(title)
//                .setBody(body)
//                .build();
//
//        MulticastMessage message = MulticastMessage.builder()
//                .setNotification(notification)
//                .addAllTokens(tokens)
//                .build();
//
//        return FirebaseMessaging.getInstance().sendMulticast(message);
//    }
//
//    public String sendNotificationWithData(String title, String body, String token,
//                                           Map<String, String> data) throws FirebaseMessagingException {
//        Notification notification = Notification.builder()
//                .setTitle(title)
//                .setBody(body)
//                .build();
//
//        Message message = Message.builder()
//                .setNotification(notification)
//                .putAllData(data)
//                .setToken(token)
//                .build();
//
//        return FirebaseMessaging.getInstance().send(message);
//    }


}
