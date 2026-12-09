package com.tapup.user_bff.dto.sms.paymentFailedSecondTimeMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentFailedSecondTimeMerchantRequest {
    private String realTimeResponse;
    private List<PaymentFailedSecondTimeMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}