package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.dto.transaction.RepaymentDto;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "repayment_schedule")
public class RepaymentSchedule extends Base implements Comparable<RepaymentSchedule>{

    private Long loanId;

    @Column(precision = 10, scale = 2)
    private BigDecimal repaymentAmountExpected;

    private LocalDate repaymentDateExpected;

    private LocalDate updatedDateExpected;

    @Column(precision = 10, scale = 2)
    private BigDecimal repaymentAmountPaid;

    private LocalDate repaymentDatePaid;

    private Integer installmentNumber;

    private String status;

    private String remarks;

    @Column(precision = 10, scale = 2)
    private BigDecimal lenderFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal borrowerFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal interestFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal lateFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(precision = 10, scale = 2)
    private BigDecimal adminFee;

    private Integer retryCount;

    private String cashFreePaymentId;

    private String cashFreeMerchantTrxId;

    private String decentroReferenceId;

    private String decentroPresentationId;

    private String partner;

    private Boolean createNextRepayment;

    private String settlementReference;

    private LocalDate settlementDate;

    private String settlementStatus;

    private Long societyFlatId;

    private Boolean isTokenPayment;

    @Column(precision = 10, scale = 2)
    private BigDecimal maxAmountToBePaid;

    private String receiveBankReferenceNumber;

    private String receiveNpciTransactionId;

    private String receiveConsumerUrn;

    @Override
    public int compareTo(RepaymentSchedule o) {
        return  getUpdatedDateExpected().compareTo(o.getUpdatedDateExpected());
    }

}
