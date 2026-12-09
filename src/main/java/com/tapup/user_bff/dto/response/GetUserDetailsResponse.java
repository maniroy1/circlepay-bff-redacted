package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.society.SocietyDetailsDto;
import com.tapup.user_bff.dto.society.SocietyFlatsDto;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.dto.user.UserSettingsDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetUserDetailsResponse {
    private UserDto userDto;
    Map<String, Integer> installmentConfig = new HashMap<>();
    Map<String, Double> membershipMap = new HashMap<>();
    private List<SocietyFlatsDto> flatsDtos;
    private SocietyDetailsDto societyDetailsDto;
    private String partner;
    private Boolean isNachActive;
    private UserSettingsDto userSettingsDto;
    private List<UserKycDetailsResponse> userKycDetails;

    private String transactionBusinessName;
}