package com.tapup.user_bff.dto.cashfree.request.newRequest;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreatePlanNewRequest {

    @JsonProperty("plan_id")
    private String planId;

    @JsonProperty("plan_name")
    private String planName;

    @JsonProperty("plan_type")
    private String planType;

    @JsonProperty("plan_currency")
    private String planCurrency;

    @JsonProperty("plan_max_amount")
    private double planMaxAmount;

    @JsonProperty("plan_max_cycles")
    private int planMaxCycles;



}
