package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class PaymentMode {
    @JsonProperty("maxLimit")
    private Long maxLimit;
    
    @JsonProperty("minLimit")
    private Long minLimit;
    
    @JsonProperty("paymentMode")
    private String paymentMode;
    
    @JsonProperty("supportsPendingStatus")
    private Boolean supportsPendingStatus;
} 