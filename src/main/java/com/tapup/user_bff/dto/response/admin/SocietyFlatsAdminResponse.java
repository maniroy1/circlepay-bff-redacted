package com.tapup.user_bff.dto.response.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SocietyFlatsAdminResponse {

    private Long societyFlatId;
    private String flatNumber;
    private String block;
    private Integer maintenanceFees;

    private String autoPayStatus;

    private String residentName;
    private String phoneNumber;

    private Long paymentSetupId;
    private LocalDate paymentStartDate;
    private LocalDate lastPaymentDate;

}
