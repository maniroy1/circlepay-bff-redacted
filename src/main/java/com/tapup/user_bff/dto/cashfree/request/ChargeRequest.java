package com.tapup.user_bff.dto.cashfree.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ChargeRequest {
    private Float amount;
    private String scheduledOn;
    private String remarks;
    private String merchantTxnId;
}
