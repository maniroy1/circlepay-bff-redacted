package com.tapup.user_bff.controller;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.cashfree.webhook.SubscriptionWebhookDto;
import com.tapup.user_bff.dto.cashfree.webhook.WebhookResponse;
import com.tapup.user_bff.service.WebhookService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Hidden
@RestController
@Slf4j
@RequestMapping("/webhook")
public class WebhookController {

    private final WebhookService webhookService;


    @Autowired
    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    // active
    @PostMapping("/cashFreeSubscription")
    public ResponseEntity cashFreeSubscription(@RequestBody WebhookResponse request) {
        log.info("Webhook controller cashFreeWebhook Payment event : {} " , request.getData().getCustomerDetails());
        try {
            webhookService.processPaymentNewNotification(request);
            return ResponseEntity.ok(BaseResponse.builder().data("OK").build());
        } catch (ApplicationException e) {
            log.error("Webhook controller cashFreeWebhook Payment Error : {}", e.getMessage());
            return ResponseEntity.ok(BaseResponse.builder().data("OK").build());
        }
    }

    @PostMapping(value = "/cashFreeSubscriptionStatus", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity cashFreeSubscriptionStatus(@RequestBody MultiValueMap<String, String> request) {
        try {
            log.info("Webhook controller cashFreeWebhook Subscription event : {} ", request);
            webhookService.processSubscriptionUpdate(request);
            return ResponseEntity.ok(BaseResponse.builder().data("OK").build());
        } catch (Exception e) {
            e.printStackTrace();
            log.error(e.toString());
            log.error("Webhook controller cashFreeWebhook Subscription Error : {}", e.getMessage());
            return ResponseEntity.ok(BaseResponse.builder().data("OK").build());
        }
    }

    @PostMapping(path = "/cashFreeSubscriptionDetails", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity cashFreeSubscriptionDetails(@RequestBody SubscriptionWebhookDto request,
                                               @RequestParam(required = false) MultiValueMap<String, String> queryParams) {

        for(String str : queryParams.keySet()){
            log.info("Query params key : {}, value: {} ", str, queryParams.getFirst(str) );
        }

        log.info("Webhook controller cashFreeSubscription event : {}  - details : {} , queryparams : {} ", request.getType(), request, queryParams);
        return ResponseEntity.ok(BaseResponse.builder().data("OK").build());
    }
}
