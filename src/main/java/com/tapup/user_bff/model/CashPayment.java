package com.tapup.user_bff.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "cash_payment")
public class CashPayment extends Base{

    private Long loanId;
    private Long repaymentScheduleId;

    @Column(precision = 10, scale = 2)
    private BigDecimal cashAmountPaid;

    private String status;

}
