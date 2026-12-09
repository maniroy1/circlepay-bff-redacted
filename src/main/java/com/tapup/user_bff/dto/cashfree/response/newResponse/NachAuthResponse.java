package com.tapup.user_bff.dto.cashfree.response.newResponse;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NachAuthResponse {

    @JsonProperty("action")
    private String action;

    @JsonProperty("cf_payment_id")
    private String cfPaymentId;

    @JsonProperty("channel")
    private String channel;

    @JsonProperty("data")
    private Data data;

    @JsonProperty("payment_amount")
    private Integer paymentAmount;

    @JsonProperty("payment_currency")
    private String paymentCurrency;

    @JsonProperty("payment_id")
    private String paymentId;

    @JsonProperty("payment_method")
    private String paymentMethod;

    @JsonProperty("payment_status")
    private String paymentStatus;

    @JsonProperty("payment_type")
    private String paymentType;

    @JsonProperty("subscription_id")
    private String subscriptionId;

    // Nested class for "data"
    @lombok.Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Data {

        @JsonProperty("url")
        private String url;

        @JsonProperty("payload")
        private Payload payload;

        @JsonProperty("content_type")
        private String contentType;

        @JsonProperty("method")
        private String method;

        // Nested class for "payload"
        @lombok.Data
        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        public static class Payload {

            @JsonProperty("AuthMode")
            private String authMode;

            @JsonProperty("BankID")
            private String bankId;

            @JsonProperty("CheckSumVal")
            private String checkSumVal;

            @JsonProperty("MandateReqDoc")
            private String mandateReqDoc;

            @JsonProperty("MerchantID")
            private String MerchantID;

            @JsonProperty("SPID")
            private String spid;
        }
    }
}