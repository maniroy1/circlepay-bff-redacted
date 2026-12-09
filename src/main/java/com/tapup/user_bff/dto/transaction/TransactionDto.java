package com.tapup.user_bff.dto.transaction;

import com.tapup.user_bff.dto.cashfree.response.newResponse.NewLinkAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewQRAuthResponse;
import com.tapup.user_bff.dto.loan.LoanApprovalDto;
import com.tapup.user_bff.model.UserTracker;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransactionDto {
    private Long userId;
    private Long ownerId;
    private Long borrowerId;
    private String name;
    private String lenderName;
    private String lenderOwnBusinessName;

    private String lenderBankAccountNo;

    private String borrowerName;
    private String borrowerOwnBusinessName;

    private String phoneNumber;
    private String collectionBy;

    private String lenderPhoneNumber;
    private String borrowerPhoneNumber;

    private Long loanId;

    private String tenure;


    private LocalDate deliveryDate;
    private LocalDate dueDate;

    private BigDecimal amount;
    private BigDecimal dailyPayAmount;


    private String status;
    private String statusText;
    private boolean receive;


    private List<RepaymentDto> payments;

    private BigDecimal paidAmount;
    private BigDecimal pendingAmount;
    private Date createdOn;
    private Date updatedOn;

    private NewQRAuthResponse.DataPayload qrAuthData;
    private NewLinkAuthResponse.DataDetails linkAuthData;

    private Boolean isPostPaid;

    private String key;

    private String userCategory;

    private BigDecimal totalDiscount;
    private String discountText;

    private String borrowerBusinessName;
    private String lenderRemarks;
    
    private LoanApprovalDto loanApproval;

    private LocalDate finalPaymentDate;

    private String partyCode;

    private List<UserTracker> borrowerTrackerData;

    private String longitude;
    private String latitude;

    public Date reviewedAt;
}
