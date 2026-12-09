package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.transaction.TransactionDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TransactionDetailResponse {

    private TransactionDto transaction;

}
