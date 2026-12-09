package com.tapup.user_bff.dto.cashfree.response;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class WebhookRequest {
    private PaymentWebhookOrderDto order;
    private PaymentWebhookPaymentDto payment;
    private PaymentWebhookCustomerDto customer_details;
}
