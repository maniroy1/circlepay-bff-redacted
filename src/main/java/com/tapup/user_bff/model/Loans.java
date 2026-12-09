package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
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
@Table(name = "loans")
public class Loans extends Base {

    private String loanType;  // P2P, BBPS, in case of BBPS we put logic of initiating bbps apis

    @Column(name = "biller_information", columnDefinition = "TEXT")
    private String billerInformation;

    private Long lenderId;
    private Long borrowerId;

    private String status;

    private Integer tenureInDays;

    private String tenure;

    private LocalDate deliveryDate;

    @Column(precision = 10, scale = 2)
    private BigDecimal loanAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal dailyPayAmount;

    @Column(precision = 10, scale = 2)
    private BigDecimal adminFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal lenderFee;

    @Column(precision = 10, scale = 2)
    private BigDecimal borrowerFee;

    private Long locId;

    private Boolean isCashClosure;

    private String planId;
    private String subscriptionId;

    private Integer subRefId;

    @Enumerated(EnumType.STRING)
    private PartnerEnum partner;

    @Column(columnDefinition = "TEXT")
    private String qrAuthData;

    @Column(columnDefinition = "TEXT")
    private String linkAuthData;

    private Boolean isPostPaid;

    private LocalDate startDate;

    @Column(unique = true)
    private String key;

    private String discountCode;

    private Integer installmentCount;

    private String decentroReferenceId;
    private String decentroMandateId;

    private String borrowerUpi;

    private Long societyFlatId;

    @Column(name = "is_bbps_payment")
    private Boolean isBbpsPayment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_category_id")
    private BillCategory billCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "utility_bill_attribute_id")
    private UtilityBillAttribute utilityBillAttribute;

    private Long lenderInvoiceId;

    private Long circlePayNachId;

    private LocalDate finalPaymentDate;             // Date set once loan is set to PAID

    private String lenderRemarks;

    private String borrowerName;
    private String borrowerPhoneNumber;
    private String borrowerBusinessName;

    private String lenderName;
    private String lenderPhoneNumber;

    private String lenderOwnerName;
    private String lenderOwnerBusinessName;
    private String lenderOwnerPhoneNumber;

    @Column(name = "is_approved")
    private Boolean isApproved;

    private LocalDate dueDate;

    private String partyCode;

    @Column(name = "longitude")
    private String longitude;

    @Column(name = "latitude")
    private String latitude;


    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "reviewed_at")
    public Date reviewedAt;

}

