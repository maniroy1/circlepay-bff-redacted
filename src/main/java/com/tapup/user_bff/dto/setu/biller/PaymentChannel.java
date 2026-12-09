package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class PaymentChannel {
    @JsonProperty("maxLimit")
    private Long maxLimit;
    
    @JsonProperty("minLimit")
    private Long minLimit;
    
    @JsonProperty("paymentChannel")
    private String paymentChannel;
    
    @JsonProperty("supportsPendingStatus")
    private Boolean supportsPendingStatus;
} 