package com.tapup.user_bff.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ScheduleRequest {
    private String phoneNumber;
    private Double amount;
    private Double dailyAmount;
    private Integer tenorDays;
    private String tenorEnum;

    private LocalDate finalPaymentDate;

    private String tenure;
    private List<SchedulePaymentDto> schedulePaymentDtos;
    private String email;

    private String requestType;

    private Boolean isPostPaid;

    private LocalDate startDate;

    private String qrCode;

    private String membershipCode;
    private String discountCode;

    private String partner;

    private Long societyFlatId;

    private Boolean isBbpsPayment;

    private Long billCategoryId;

    private Long utilityBillAttributeId;

    private Map<String, String> utilityBillAttributeValues;

    private String action; // PAY or RECEIVE

    private String borrowerBusinessName;

    private String lenderRemarks;

    private Long lenderUserMappingId;

    private String latitude;
    private String longitude;
}
