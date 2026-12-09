package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.RepaymentAttemptStatus;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "repayment_attempts")
public class RepaymentAttempts extends Base {


    private Long loanId;

    private Long repaymentScheduleId;

    private String paymentId;

    private String subscriptionId;

    private LocalDate repaymentDateAttempt;

    private LocalDate scheduledOn;

    private String status;   // RepaymentAttemptStatus Enum

    private String cfPaymentId;

    private String cfSubscriptionId;

    private String paymentType;

    @Column(precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(precision = 10, scale = 2)
    private BigDecimal discount;

    private String description;

    private String decentroReferenceId;

    private String decentroPresentationId;

    private LocalDateTime decentroPresentationTime;

    private String partner;

    private String remarks;

}
