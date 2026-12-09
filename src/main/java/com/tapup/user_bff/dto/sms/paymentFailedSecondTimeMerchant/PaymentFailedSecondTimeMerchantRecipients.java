package com.tapup.user_bff.dto.sms.paymentFailedSecondTimeMerchant;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentFailedSecondTimeMerchantRecipients {
    private String mobiles;
    private String var1;
    private String var2;
    private String var3;
}