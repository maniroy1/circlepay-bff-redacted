package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.user.UserDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PartialKycUpdateResponse {
    private UserDto userDto;
}
