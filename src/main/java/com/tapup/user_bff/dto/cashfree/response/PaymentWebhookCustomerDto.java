package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentWebhookCustomerDto {
    private String customer_name;
    private String customer_email;
    private String customer_phone;
}
