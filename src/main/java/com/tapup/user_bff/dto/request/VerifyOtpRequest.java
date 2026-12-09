package com.tapup.user_bff.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VerifyOtpRequest {
    @NotEmpty
    private String phoneNumber;
    private String otp;

    private String action; // payment_update, transaction_cancel, invoice_update
}
