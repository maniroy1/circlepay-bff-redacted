package com.tapup.user_bff.dto.cashfree.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateSubscriptionRequest {

    private String subscriptionId;
    private String planId;

    private String customerName;
    private String customerPhone;
    private String customerEmail;

    private String returnUrl;

    private Integer authAmount;

    private String expiresOn;

    private Integer linkExpiry;

    private String[] notificationChannels;

    private Boolean refundAuthAmount;

}
