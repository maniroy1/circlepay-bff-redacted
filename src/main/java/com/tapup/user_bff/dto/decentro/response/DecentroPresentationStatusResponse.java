package com.tapup.user_bff.dto.decentro.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DecentroPresentationStatusResponse {

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("api_status")
    private String apiStatus;

    @JsonProperty("message")
    private String message;

    @JsonProperty("data")
    private PresentationStatusData data;

    @JsonProperty("response_key")
    private String responseKey;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PresentationStatusData {

        @JsonProperty("presentation_detail")
        private PresentationDetail presentationDetail;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PresentationDetail {

        @JsonProperty("status")
        private String status;

        @JsonProperty("status_description")
        private String statusDescription;

        @JsonProperty("bank_reference_number")
        private String bankReferenceNumber;

        @JsonProperty("npci_txn_id")
        private String npciTxnId;

        @JsonProperty("transaction_authentication_timestamp")
        private String transactionAuthenticationTimestamp;
    }
}