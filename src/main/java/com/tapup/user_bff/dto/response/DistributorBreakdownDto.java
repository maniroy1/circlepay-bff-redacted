package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DistributorBreakdownDto {
    private String distributorName;
    private Integer transactionCount;
    private String totalAmount;
}