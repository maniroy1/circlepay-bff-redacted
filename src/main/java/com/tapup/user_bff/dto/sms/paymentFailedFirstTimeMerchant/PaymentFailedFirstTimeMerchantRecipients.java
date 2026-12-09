package com.tapup.user_bff.dto.sms.paymentFailedFirstTimeMerchant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentFailedFirstTimeMerchantRecipients {
    private String mobiles;
    private String var1;
    private String var2;
    private String var3;
}