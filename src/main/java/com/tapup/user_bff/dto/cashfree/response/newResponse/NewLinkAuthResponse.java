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
public class NewLinkAuthResponse {

    @JsonProperty("action")
    private String action;

    @JsonProperty("cf_payment_id")
    private String cfPaymentId;

    @JsonProperty("channel")
    private String channel;

    @JsonProperty("data")
    private DataDetails data;

    @JsonProperty("payment_amount")
    private int paymentAmount;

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
    @Data
    public static class DataDetails {

        @JsonProperty("url")
        private String url;

        @JsonProperty("payload")
        private Payload payload;

        @JsonProperty("content_type")
        private String contentType;

        @JsonProperty("method")
        private String method;

        // Nested class for "payload"
        @Data
        public static class Payload {

            @JsonProperty("paymentType")
            private String paymentType;

            @JsonProperty("upiIntentData")
            private UpiIntentData upiIntentData;

            @JsonProperty("androidAuthAppLinks")
            private UpiIntentData.AppLinks androidAuthAppLinks;

            @JsonProperty("iosAuthAppLinks")
            private UpiIntentData.AppLinks iosAuthAppLinks;

            // Nested class for "upiIntentData"
            @Data
            public static class UpiIntentData {

                @JsonProperty("androidAuthAppLinks")
                private AppLinks androidAuthAppLinks;

                @JsonProperty("iosAuthAppLinks")
                private AppLinks iosAuthAppLinks;

                // Nested class for "androidAuthAppLinks" and "iosAuthAppLinks"
                @Data
                public static class AppLinks {

                    @JsonProperty("AMAZONPAY")
                    private String amazonPay;

                    @JsonProperty("BHIM")
                    private String bhim;

                    @JsonProperty("DEFAULT")
                    private String defaultLink;

                    @JsonProperty("GPAY")
                    private String gpay;

                    @JsonProperty("PAYTM")
                    private String paytm;

                    @JsonProperty("PHONEPE")
                    private String phonepe;
                }
            }
        }
    }
}
