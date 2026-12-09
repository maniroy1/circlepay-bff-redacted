package com.tapup.user_bff.dto.response.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EmailLoginOtpResponse {
    private String email;
    private Boolean isSuccess;
}
