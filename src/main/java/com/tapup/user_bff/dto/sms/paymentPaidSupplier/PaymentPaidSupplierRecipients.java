package com.tapup.user_bff.dto.sms.paymentPaidSupplier;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentPaidSupplierRecipients {
    private String mobiles;
    private String var1;
    private String var2;
    private String var3;
}