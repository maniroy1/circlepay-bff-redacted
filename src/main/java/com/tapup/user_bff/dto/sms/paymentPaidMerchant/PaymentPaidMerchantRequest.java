package com.tapup.user_bff.dto.sms.paymentPaidMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentPaidMerchantRequest {
    private String realTimeResponse;
    private List<PaymentPaidMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}