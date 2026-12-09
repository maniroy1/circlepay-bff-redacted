package com.tapup.user_bff.dto.transaction;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RepaymentDto implements Comparable<RepaymentDto>{

    private Long repaymentId;
    private BigDecimal repaymentAmountExpected;
    private BigDecimal discountAmount;

    private LocalDate repaymentDateExpected;

    private LocalDate updatedDateExpected;

    private String status;

    private String remarksHeader;
    private String remarks;

    private String bankTrxId;
    private LocalDate bankSettlementDate;


    @Override
    public int compareTo(RepaymentDto o) {
        return  getRepaymentDateExpected().compareTo(o.getRepaymentDateExpected());
    }

}
