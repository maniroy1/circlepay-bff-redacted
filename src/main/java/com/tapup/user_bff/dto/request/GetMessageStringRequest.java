package com.tapup.user_bff.dto.request;

import com.tapup.user_bff.app_enum.ACTION;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetMessageStringRequest {
    private ACTION action;
    private Long loanId;
}