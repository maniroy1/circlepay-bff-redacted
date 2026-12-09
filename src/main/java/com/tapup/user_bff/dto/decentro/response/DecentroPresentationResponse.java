package com.tapup.user_bff.dto.decentro.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DecentroPresentationResponse {

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("api_status")
    private String apiStatus;

    @JsonProperty("message")
    private String message;

    @JsonProperty("data")
    @JsonIgnoreProperties(ignoreUnknown = true)
    private PresentationData data;

    @JsonProperty("response_key")
    private String responseKey;

    @Data
    public static class PresentationData {

        @JsonProperty("presentation_status")
        private String presentationStatus;

        @JsonProperty("debit_date")
        @JsonFormat(pattern = "MMM dd, yyyy hh:mm:ss a")
        private String debitDate; // Keeping it as String because of the format

        @JsonProperty("decentro_mandate_id")
        private String decentroMandateId;

        @JsonProperty("amount")
        private String amount;

        @JsonProperty("presentation_sequence_id")
        private String presentationSequenceId;
    }
}
