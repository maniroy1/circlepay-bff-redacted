package com.tapup.user_bff.dto.request.ping;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RewardsRequest {

    private BigDecimal totalBudget;
    int totalFlats;
    int minReward;
    int maxReward;

}
