package com.tapup.user_bff.dto.decentro.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DecentroRefundResponse {

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("api_status")
    private String apiStatus;

    @JsonProperty("message")
    private String message;

    @JsonProperty("data")
    @JsonIgnoreProperties(ignoreUnknown = true)
    private RefundData data;

    @JsonProperty("response_key")
    private String responseKey;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RefundData {

        @JsonProperty("refund_status")
        private String refundStatus;

        @JsonProperty("refund_status_description")
        private String refundStatusDescription;

        @JsonProperty("refund_amount")
        private Double refundAmount;

        @JsonProperty("original_reference_id")
        private String originalReferenceId;

        @JsonProperty("original_decentro_txn_id")
        private String originalDecentroTxnId;

        @JsonProperty("original_bank_reference_number")
        private String originalBankReferenceNumber;
    }
}