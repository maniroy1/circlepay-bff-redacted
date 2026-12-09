package com.tapup.user_bff.model.program;

import com.tapup.user_bff.app_enum.BonusPartnerType;
import com.tapup.user_bff.app_enum.BonusStatus;
import com.tapup.user_bff.model.Base;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_bonus")
public class UserBonus extends Base {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "onboarded_user_id")
    private Long onboardedUserId;

    @Column(name = "transaction_count")
    private Integer transactionCount;

    @Column(name = "loan_id")
    private Long loanId;

    @Column(name = "partner_program_master_id")
    private Long partnerProgramMasterId;

    @Column(name = "program_type")
    private String programType;

    @Enumerated(EnumType.STRING)
    @Column(name = "partner_type")
    private BonusPartnerType partnerType;

    @Column(name = "amount", precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "bonus_status")
    private BonusStatus bonusStatus;

    @Column(name = "reason")
    private String reason;

    @Column(name = "is_scratched")
    private Boolean isScratched = false;
} 