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
public class CreateAuthNewRequest {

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
    public static class PaymentMethod {

        @JsonProperty("upi")
        private Upi upi;

        // Nested class for "upi" object
        @Data
        public static class Upi {
            @JsonProperty("channel")
            private String channel;
        }
    }
}
