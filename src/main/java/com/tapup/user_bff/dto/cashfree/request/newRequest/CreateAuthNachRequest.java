package com.tapup.user_bff.dto.cashfree.request.newRequest;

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
public class CreateAuthNachRequest {

    @JsonProperty("payment_method")
    private PaymentMethod paymentMethod;

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("payment_id")
    private String paymentId;

    @JsonProperty("payment_type")
    private String paymentType;

    @JsonProperty("payment_remarks")
    private String paymentRemarks;

    @JsonProperty("subscription_session_id")
    private String subscriptionSessionId;

    // Nested class for "payment_method"
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PaymentMethod {

        @JsonProperty("enach")
        private Enach enach;

        // Nested class for "enach" object
        @Data
        @Builder
        @AllArgsConstructor
        @NoArgsConstructor
        public static class Enach {
            @JsonProperty("auth_mode")
            private String authMode;

            @JsonProperty("channel")
            private String channel;

            @JsonProperty("account_bank_code")
            private String accountBankCode;

            @JsonProperty("account_holder_name")
            private String accountHolderName;

            @JsonProperty("account_ifsc")
            private String accountIfsc;

            @JsonProperty("account_number")
            private String accountNumber;

            @JsonProperty("account_type")
            private String accountType;
        }
    }
}