package com.tapup.user_bff.controller;

import com.google.firebase.messaging.FirebaseMessagingException;
import com.tapup.user_bff.dto.notification.PushNotificationDto;
import com.tapup.user_bff.service.FirebaseNotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/push/notifications")
public class PushNotificationController {
    @Autowired
    private FirebaseNotificationService firebaseService;

    @PostMapping("/send")
    public ResponseEntity<String> sendNotification(@RequestBody PushNotificationDto request) {
        try {
            String response = firebaseService.sendNotification(
                    request.getTitle(),
                    request.getBody(),
                    request.getToken()
            );
            return ResponseEntity.ok(response);
        } catch (FirebaseMessagingException e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }

    @PostMapping("/send/new")
    public ResponseEntity<String> sendNewNotification(@RequestBody PushNotificationDto request) {
        try {
            String response = firebaseService.sendUpdatedNotification(
                    request.getTitle(),
                    request.getBody(),
                    request.getToken(),
                    request.getScreen(),
                    request.getParams()
            );
            return ResponseEntity.ok(response);
        } catch (FirebaseMessagingException e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}
