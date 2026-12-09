package com.tapup.user_bff.dto.cashfree.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreatePlanDto {

    private String planId;
    private String planName;
    private String type;
    private String currency;
    private Double maxAmount;
    private Integer maxCycles;
    private String description;
    private Boolean isActive;

    private String addedOn;
}
