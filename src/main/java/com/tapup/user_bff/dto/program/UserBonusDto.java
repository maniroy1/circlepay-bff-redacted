package com.tapup.user_bff.dto.program;

import com.tapup.user_bff.app_enum.BonusPartnerType;
import com.tapup.user_bff.app_enum.BonusStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserBonusDto {

    private Long id;
    private Long userId;
    private Long onboardedUserId;
    private Integer transactionCount;
    private Long loanId;
    private Long partnerProgramMasterId;
    private String programType;
    private BonusPartnerType partnerType;
    private BigDecimal amount;
    private BonusStatus bonusStatus;
    private String reason;
    private Boolean isScratched;
    private Double maxDiscount;
    List<String> bonusCondition;
}