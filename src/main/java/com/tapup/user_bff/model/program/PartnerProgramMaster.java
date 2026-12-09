package com.tapup.user_bff.model.program;

import com.tapup.user_bff.model.Base;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "partner_program_master")
public class PartnerProgramMaster extends Base {

    @Column(name = "program_type")
    private String programType;

    @Column(name = "partner_type")
    private String partnerType;

    @Column(name = "min_percentage", precision = 5, scale = 2)
    private BigDecimal minPercentage;

    @Column(name = "max_percentage", precision = 5, scale = 2)
    private BigDecimal maxPercentage;

    @Column(name = "max_reward_in_rupees", precision = 10, scale = 2)
    private BigDecimal maxRewardInRupees;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_active")
    private Boolean isActive;
} 