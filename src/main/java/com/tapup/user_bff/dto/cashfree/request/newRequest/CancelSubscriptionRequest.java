package com.tapup.user_bff.dto.cashfree.request.newRequest;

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
public class CancelSubscriptionRequest {

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("action")
    private String action;

}
