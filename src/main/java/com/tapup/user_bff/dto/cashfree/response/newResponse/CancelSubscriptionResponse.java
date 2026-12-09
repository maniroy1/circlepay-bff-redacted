package com.tapup.user_bff.dto.cashfree.response.newResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.time.ZonedDateTime;

@Data
public class CancelSubscriptionResponse {

    @JsonProperty("authorisation_details")
    private AuthorisationDetails authorisationDetails;

    @JsonProperty("cf_subscription_id")
    private String cfSubscriptionId;

    @JsonProperty("customer_details")
    private CustomerDetails customerDetails;

    @JsonProperty("plan_details")
    private PlanDetails planDetails;

    @JsonProperty("subscription_expiry_time")
    private ZonedDateTime subscriptionExpiryTime;

    @JsonProperty("subscription_first_charge_time")
    private String subscriptionFirstChargeTime;

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("subscription_meta")
    private SubscriptionMeta subscriptionMeta;

    @JsonProperty("subscription_note")
    private String subscriptionNote;

    @JsonProperty("subscription_session_id")
    private String subscriptionSessionId;

    @JsonProperty("subscription_payment_splits")
    private Object subscriptionPaymentSplits;  // Could be a specific type if needed

    @JsonProperty("subscription_status")
    private String subscriptionStatus;

    @JsonProperty("subscription_tags")
    private Object subscriptionTags; // Could be a specific type if needed

    // AuthorisationDetails Inner Class
    @Data
    public static class AuthorisationDetails {

        @JsonProperty("authorization_amount")
        private int authorizationAmount;

        @JsonProperty("authorization_amount_refund")
        private boolean authorizationAmountRefund;

        @JsonProperty("authorization_reference")
        private String authorizationReference;

        @JsonProperty("authorization_time")
        private ZonedDateTime authorizationTime;

        @JsonProperty("authorization_status")
        private String authorizationStatus;

        @JsonProperty("payment_id")
        private String paymentId;

        @JsonProperty("payment_method")
        private String paymentMethod;
    }

    // CustomerDetails Inner Class
    @Data
    public static class CustomerDetails {

        @JsonProperty("customer_name")
        private String customerName;

        @JsonProperty("customer_email")
        private String customerEmail;

        @JsonProperty("customer_phone")
        private String customerPhone;

        @JsonProperty("customer_bank_account_holder_name")
        private String customerBankAccountHolderName;

        @JsonProperty("customer_bank_account_number")
        private String customerBankAccountNumber;

        @JsonProperty("customer_bank_ifsc")
        private String customerBankIfsc;

        @JsonProperty("customer_bank_code")
        private String customerBankCode;

        @JsonProperty("customer_bank_account_type")
        private String customerBankAccountType;
    }

    // PlanDetails Inner Class
    @Data
    public static class PlanDetails {

        @JsonProperty("plan_id")
        private String planId;

        @JsonProperty("plan_name")
        private String planName;

        @JsonProperty("plan_type")
        private String planType;

        @JsonProperty("plan_max_cycles")
        private int planMaxCycles;

        @JsonProperty("plan_recurring_amount")
        private int planRecurringAmount;

        @JsonProperty("plan_max_amount")
        private int planMaxAmount;

        @JsonProperty("plan_interval_type")
        private String planIntervalType;

        @JsonProperty("plan_intervals")
        private int planIntervals;

        @JsonProperty("plan_currency")
        private String planCurrency;

        @JsonProperty("plan_note")
        private String planNote;

        @JsonProperty("plan_status")
        private String planStatus;
    }

    // SubscriptionMeta Inner Class
    @Data
    public static class SubscriptionMeta {

        @JsonProperty("return_url")
        private String returnUrl;
    }

}
