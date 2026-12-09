package com.tapup.user_bff.model;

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
@Table(name = "schedule_update_tracker")
public class ScheduleUpdateTracker extends Base {

    @Column(name = "loan_id")
    private Long loanId;

    @Column(name = "repayment_schedule_id")
    private Long repaymentScheduleId;

    @Column(name = "old_amount", precision = 10, scale = 2)
    private BigDecimal oldAmount;

    @Column(name = "new_amount", precision = 10, scale = 2)
    private BigDecimal newAmount;

    @Column(name = "old_date")
    private LocalDate oldDate;

    @Column(name = "new_date")
    private LocalDate newDate;

    @Column(name = "actor_id")
    private Long actorId;

    @Column(name = "remarks", length = 500)
    private String remarks;
}