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
public class CreatePlanNewResponse {

    @JsonProperty("plan_currency")
    private String planCurrency;

    @JsonProperty("plan_id")
    private String planId;

    @JsonProperty("plan_interval_type")
    private String planIntervalType;

    @JsonProperty("plan_intervals")
    private Integer planIntervals;

    @JsonProperty("plan_max_amount")
    private Double planMaxAmount;

    @JsonProperty("plan_max_cycles")
    private Integer planMaxCycles;

    @JsonProperty("plan_name")
    private String planName;

    @JsonProperty("plan_note")
    private String planNote;

    @JsonProperty("plan_recurring_amount")
    private Integer planRecurringAmount;

    @JsonProperty("plan_status")
    private String planStatus;

    @JsonProperty("plan_type")
    private String planType;
}
