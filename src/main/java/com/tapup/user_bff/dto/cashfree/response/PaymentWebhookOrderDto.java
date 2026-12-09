package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentWebhookOrderDto {
    private String order_id;
    private Float order_amount;
    private String order_currency;
}
