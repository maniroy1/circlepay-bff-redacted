package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.app_enum.AuthAction;
import com.tapup.user_bff.app_enum.UserState;
import com.tapup.user_bff.dto.user.UserDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class VerifyOtpResponse {

    private String phoneNumber;
    private String email;
    private Boolean isSuccess;
    private AuthAction authAction;
    private UserState userState;
    private String token;
    private UserDto userDto;
}
