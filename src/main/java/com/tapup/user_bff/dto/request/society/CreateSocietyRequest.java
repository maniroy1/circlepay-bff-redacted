package com.tapup.user_bff.dto.request.society;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateSocietyRequest {

    private Long id;
    private Long adminId;
    private Integer totalFlats;
    private String societyName;
    private String address;

    private BigDecimal totalBudget;

    private Integer minReward;
    private Integer maxReward;
}
