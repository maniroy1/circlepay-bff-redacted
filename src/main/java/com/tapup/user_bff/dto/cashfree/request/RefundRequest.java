package com.tapup.user_bff.dto.cashfree.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RefundRequest {

    private Integer paymentId;
    private String merchantTxnId;
    private String merchantRefundId;
    private Float refundAmount;
    private String refundNode;
    private String requestedSpeed; // STANDARD is applicable for - "UPI".

}
