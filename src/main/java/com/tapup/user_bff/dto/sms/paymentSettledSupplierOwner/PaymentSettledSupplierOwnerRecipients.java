package com.tapup.user_bff.dto.sms.paymentSettledSupplierOwner;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentSettledSupplierOwnerRecipients {
    private String mobiles;
    private String var1;
    private String var2;
    private String var3;
    private String var4;
}