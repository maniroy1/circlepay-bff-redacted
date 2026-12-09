package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PaymentSendOtpRequest {

    private String phoneNumber;

    private String action; // payment_update, transaction_cancel, invoice_update
}
