package com.tapup.user_bff.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SchedulePaymentDto {

    private Double amount;

    private LocalDate paymentDate;

    private LocalDate updatedPaymentDate;

    private Double discountAmount;

    private Boolean createNextPayment;

    private Boolean isTokenPayment;

}
