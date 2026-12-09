package com.tapup.user_bff.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilityBillTypeUpsertRequest {
    private String name;
    private String code;
    private String description;
    private Boolean isActive;
} 