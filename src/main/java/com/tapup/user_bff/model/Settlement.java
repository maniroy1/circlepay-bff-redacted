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
@Table(name = "settlements")
public class Settlement extends Base {

    @Column(name = "bank_utr_no")
    private String bankUtrNo;

    @Column(name = "settlement_date")
    private LocalDate settlementDate;

    @Column(name = "settlement_amount", precision = 10, scale = 2)
    private BigDecimal settlementAmount;

    @Column(name = "settlement_account_no")
    private String settlementAccountNo;

    @Column(name = "settlement_account_ifsc")
    private String settlementAccountIfsc;

    @Column(name = "settlement_account_branch")
    private String settlementAccountBranch;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "customer_business_name")
    private String customerBusinessName;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "collection_by")
    private String collectionBy;

    @Column(name = "circle_pay_transaction_id")
    private String circlePayTransactionId;

    @Column(name = "circle_pay_transaction_date")
    private LocalDate circlePayTransactionDate;

    @Column(name = "autopay_setup_date")
    private LocalDate autopaySetupDate;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;


    @Column(name = "party_code")
    private String partyCode;

    private Long repaymentScheduleId;

    private Long loanId;
    private Long lenderId;      // will keep lenderownerid if lenderowner exists else it will keep lenderid
    private Long borrowerId;

    private Boolean emailSent;
}