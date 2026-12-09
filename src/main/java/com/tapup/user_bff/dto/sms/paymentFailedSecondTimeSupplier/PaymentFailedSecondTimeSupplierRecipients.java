package com.tapup.user_bff.dto.sms.paymentFailedSecondTimeSupplier;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentFailedSecondTimeSupplierRecipients {
    private String mobiles;
    private String var1;
    private String var2;
    private String var3;
}