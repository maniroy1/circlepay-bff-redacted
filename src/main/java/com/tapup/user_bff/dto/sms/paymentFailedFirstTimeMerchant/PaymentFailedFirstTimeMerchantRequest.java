package com.tapup.user_bff.dto.sms.paymentFailedFirstTimeMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentFailedFirstTimeMerchantRequest {
    private String realTimeResponse;
    private List<PaymentFailedFirstTimeMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}