package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RefundResponse {

    private String subRefundId;
    private String merchantRefundId;
    private Integer paymentId;
    private Integer subReferenceId;
    private Integer refundAmount;
    private String refundStatus;

}
