package com.tapup.user_bff.dto.cashfree.request.newRequest;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateSubscriptionNewRequest {

    private CustomerDetails customer_details;

    private PlanDetails plan_details;

    private AuthorizationDetails authorization_details;

    private SubscriptionMeta subscription_meta;

    private String subscription_id;

    private String subscription_expiry_time;

    private String subscription_note;

    // Nested class for customer details
    @Data
    public static class CustomerDetails {
        private String customer_name;

        private String customer_email;

        private String customer_phone;
    }

    // Nested class for plan details
    @Data
    public static class PlanDetails {
        private String plan_id;
    }

    // Nested class for authorization details
    @Data
    public static class AuthorizationDetails {
        private Integer authorization_amount;

        private Boolean authorization_amount_refund;

        private String[] payment_methods;
    }

    // Nested class for subscription meta
    @Data
    public static class SubscriptionMeta {
        private String return_url;
        private String[] notification_channel;
    }
}
