package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.transaction.TransactionDto;
import com.tapup.user_bff.model.Loans;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetTransactionsResponse {
    private List<TransactionDto> transactionDtos;
    private BigDecimal receiveAmount;
    private BigDecimal payAmount;
    private Long totalElements;

}
