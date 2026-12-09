package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChargeSubscriptionDto {

    private Integer paymentId;
    private Integer subReferenceId;

    private String currency;
    private Integer amount;

    private Integer cycle;
    private String status;

    private String addedOn;
    private Integer retryAttempts;

    private String remarks;
    private String failureReason;

    private String scheduledOn;
    private String initiatedOn;

    private String merchantTxnId;

}
