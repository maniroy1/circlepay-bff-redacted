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
public class SocietyFlatsPaymentsResponse {

    private Long societyFlatId;
    private String flatNumber;
    private String block;
    private Integer maintenanceFees;

    private String residentName;

    private Long paymentId;
    private LocalDate paymentDate;
    private String paymentStatus;
    private String settlementReference;

}
