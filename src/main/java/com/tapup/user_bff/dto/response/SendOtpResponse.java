package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SendOtpResponse {
    private String phoneNumber;
    private Boolean isSuccess;
}
