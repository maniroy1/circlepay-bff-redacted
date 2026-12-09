package com.tapup.user_bff.dto.decentro.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DecentroRefundRequest {

    @JsonProperty("reference_id")
    private String referenceId;

    @JsonProperty("original_transaction_id")
    private String originalTransactionId;

    @JsonProperty("purpose_message")
    private String purposeMessage;

    @JsonProperty("amount")
    private double amount;
}