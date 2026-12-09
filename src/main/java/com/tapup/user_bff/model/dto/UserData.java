package com.tapup.user_bff.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserData {

    Map<String, Integer> installmentConfig = new HashMap<>();
    Map<String,Double> recurringConfig = new HashMap<>();

    List<MembershipConfig> membershipConfigs = new ArrayList<>();

}
