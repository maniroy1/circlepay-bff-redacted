package com.tapup.user_bff.dto.request.user;

import com.tapup.user_bff.model.dto.MembershipConfig;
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
public class UpdateUserDetailsRequest {

    private String pan;
    private String aadhar;
    private String address;

    private String phoneNumber;
    private String businessName;

    private String beneficiaryAccountName;
    private String beneficiaryAccountNumber;
    private String beneficiaryIfscCode;

    private String category;
    private Boolean isBusiness;

//    List<MembershipConfig> membershipConfigs = new ArrayList<>();

    Map<String, Double> membershipMap = new HashMap<>();

    Map<Integer, Double> dailyDiscountMap = new HashMap<>();
    Map<Integer, Double> weeklyDiscountMap = new HashMap<>();
    Map<Integer, Double> monthlyDiscountMap = new HashMap<>();
    Map<Integer, Double> quarterlyDiscountMap = new HashMap<>();
    Map<Integer, Double> halfYearlyDiscountMap = new HashMap<>();
    Map<Integer, Double> yearlyDiscountMap = new HashMap<>();


    Map<String, String> dailyDiscountDescription = new HashMap<>();
    Map<String, String> weeklyDiscountDescription = new HashMap<>();
    Map<String, String> monthlyDiscountDescription = new HashMap<>();
    Map<String, String> quarterlyDiscountDescription = new HashMap<>();
    Map<String, String> halfYearlyDiscountDescription = new HashMap<>();
    Map<String, String> yearlyDiscountDescription = new HashMap<>();


}
