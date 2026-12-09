package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentWebhookPaymentDto {

    private String cf_payment_id;
    private String payment_status;
    private Float payment_amount;
    private String payment_currency;
    private String payment_message;
    private String payment_time;


}
