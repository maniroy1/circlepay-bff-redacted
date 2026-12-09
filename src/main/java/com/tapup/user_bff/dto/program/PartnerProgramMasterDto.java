package com.tapup.user_bff.dto.program;

import com.tapup.user_bff.app_enum.ProgramType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PartnerProgramMasterDto {
    private Long id;
    private ProgramType programType;
    private String partnerType;
    private BigDecimal minPercentage;
    private BigDecimal maxPercentage;
    private BigDecimal maxRewardInRupees;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean isActive;
} 