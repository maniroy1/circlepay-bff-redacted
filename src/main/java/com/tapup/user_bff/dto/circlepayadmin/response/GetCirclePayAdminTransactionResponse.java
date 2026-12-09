package com.tapup.user_bff.dto.circlepayadmin.response;

import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.model.UserTracker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetCirclePayAdminTransactionResponse {
    private GetTransactionsResponse response;
}
