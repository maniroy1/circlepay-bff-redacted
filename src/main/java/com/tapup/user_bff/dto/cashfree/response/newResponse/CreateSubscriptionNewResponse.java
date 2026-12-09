package com.tapup.user_bff.dto.cashfree.response.newResponse;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateSubscriptionNewResponse {

    @JsonProperty("authorization_details")
    private AuthorizationDetails authorizationDetails;

    @JsonProperty("cf_subscription_id")
    private String cfSubscriptionId;

    @JsonProperty("customer_details")
    private CustomerDetails customerDetails;

    @JsonProperty("plan_details")
    private PlanDetails planDetails;

    @JsonProperty("subscription_expiry_time")
    private String subscriptionExpiryTime;

    @JsonProperty("subscription_first_charge_time")
    private String subscriptionFirstChargeTime;

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("subscription_meta")
    private SubscriptionMeta subscriptionMeta;

    @JsonProperty("subscription_payment_splits")
    private Object subscriptionPaymentSplits;

    @JsonProperty("subscription_session_id")
    private String subscriptionSessionId;

    @JsonProperty("subscription_status")
    private String subscriptionStatus;

    @JsonProperty("subscription_tags")
    private Object subscriptionTags;

    // Nested class for authorization details
    @Data
    public static class AuthorizationDetails {
        @JsonProperty("authorization_amount")
        private Integer authorizationAmount;

        @JsonProperty("authorization_amount_refund")
        private Boolean authorizationAmountRefund;

        @JsonProperty("authorization_reference")
        private String authorizationReference;

        @JsonProperty("authorization_time")
        private String authorizationTime;

        @JsonProperty("authorization_status")
        private String authorizationStatus;

        @JsonProperty("payment_id")
        private String paymentId;

        @JsonProperty("payment_method")
        private String paymentMethod;

        @JsonProperty("instrument_id")
        private String instrumentId;
    }

    // Nested class for customer details
    @Data
    public static class CustomerDetails {
        @JsonProperty("customer_name")
        private String customerName;

        @JsonProperty("customer_email")
        private String customerEmail;

        @JsonProperty("customer_phone")
        private String customerPhone;
    }

    // Nested class for plan details
    @Data
    public static class PlanDetails {
        @JsonProperty("plan_id")
        private String planId;

        @JsonProperty("plan_name")
        private String planName;

        @JsonProperty("plan_type")
        private String planType;

        @JsonProperty("plan_max_cycles")
        private Integer planMaxCycles;

        @JsonProperty("plan_recurring_amount")
        private Integer planRecurringAmount;

        @JsonProperty("plan_max_amount")
        private Integer planMaxAmount;

        @JsonProperty("plan_interval_type")
        private String planIntervalType;

        @JsonProperty("plan_intervals")
        private Integer planIntervals;

        @JsonProperty("plan_currency")
        private String planCurrency;

        @JsonProperty("plan_note")
        private String planNote;

        @JsonProperty("plan_status")
        private String planStatus;
    }

    // Nested class for subscription meta
    @Data
    public static class SubscriptionMeta {
        @JsonProperty("return_url")
        private String returnUrl;
    }
}
