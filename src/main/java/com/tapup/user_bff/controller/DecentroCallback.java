package com.tapup.user_bff.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.dto.decentro.response.MandateCallbackResponse;
import com.tapup.user_bff.dto.decentro.webhook.PresentationCallback;
import com.tapup.user_bff.dto.decentro.webhook.RegistrationStatus;
import com.tapup.user_bff.model.DecentroTracker;
import com.tapup.user_bff.service.DecentroWebhookService;
import com.tapup.user_bff.utils.EmailService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Hidden
@RestController
@Slf4j
@RequestMapping("/decentro")
public class DecentroCallback {


    private final ObjectMapper objectMapper;
    private final DecentroWebhookService decentroWebhookService;
    private final EmailService emailService;

    @Autowired
    public DecentroCallback(ObjectMapper objectMapper, DecentroWebhookService decentroWebhookService,  EmailService emailService) {
        this.objectMapper = objectMapper;
        this.decentroWebhookService = decentroWebhookService;
        this.emailService = emailService;
    }

    @PostMapping("/upi_registration_status")
    public ResponseEntity<MandateCallbackResponse> registrationCallback(@RequestBody RegistrationStatus request) {
        MandateCallbackResponse response = MandateCallbackResponse.builder()
                .response_code("CB_S00000")
                .build();

        try {
            log.info("Received Decentro UPI registration webhook: {}", request.toString());
            DecentroTracker decentroTracker = decentroWebhookService.processDecentroSubscriptionUpdate(request);
            if(decentroTracker != null && decentroTracker.getId() != null)
                response.setResponse_code(String.format("CB_S%08d", decentroTracker.getId()));

        } catch (Exception e) {
            log.error("Error in processing decentro upi registration webhook : ", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Mandate registration callback",
                    e,
                    "production-server-1",
                    "Production",
                    "DecentroCallback"
            );
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/upi_presentation_status")
    public ResponseEntity<MandateCallbackResponse> presentationCallback(@RequestBody PresentationCallback request) {
        MandateCallbackResponse response = MandateCallbackResponse.builder()
                .response_code("CB_S00000")
                .build();
        try {
            log.info("Received Decentro UPI presentation webhook: {}", request.toString());
            DecentroTracker decentroTracker = decentroWebhookService.processDecentroPaymentUpdate(request);
            if(decentroTracker != null && decentroTracker.getId() != null)
                response.setResponse_code(String.format("CB_S%08d", decentroTracker.getId()));
        } catch (Exception e) {
            log.error("Error in processing decentro upi presentation webhook : ", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Mandate presentation callback",
                    e,
                    "production-server-1",
                    "Production",
                    "DecentroCallback"
            );
        }
        return ResponseEntity.ok(response);
    }

}
