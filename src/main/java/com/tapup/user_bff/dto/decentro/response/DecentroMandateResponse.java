package com.tapup.user_bff.dto.decentro.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Map;

@Data
public class DecentroMandateResponse {


    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("api_status")
    private String apiStatus;

    private String message;

    @JsonProperty("data")
    private Data data;

    @JsonProperty("response_key")
    private String responseKey;

    @lombok.Data
    public static class Data {
        @JsonProperty("mandate_detail")
        private MandateDetail mandateDetail;

    }

    @lombok.Data
    public static class MandateDetail {

        @JsonProperty("decentro_mandate_id")
        private String decentroMandateId;

        @JsonProperty("mandate_status")
        private String mandateStatus;

        @JsonProperty("mandate_links")
        private Map<String, String> mandateLinks;

    }

}
