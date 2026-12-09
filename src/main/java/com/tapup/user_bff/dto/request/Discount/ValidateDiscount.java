package com.tapup.user_bff.dto.request.Discount;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ValidateDiscount {

    private String discountCode;
    private String phoneNumber;
    private Double amount;

}
