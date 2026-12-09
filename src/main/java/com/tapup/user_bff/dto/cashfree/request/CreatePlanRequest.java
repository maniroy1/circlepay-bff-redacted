package com.tapup.user_bff.dto.cashfree.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreatePlanRequest {
    private String planId;
    private String planName;
    private String type;
    private Double maxAmount;
}
