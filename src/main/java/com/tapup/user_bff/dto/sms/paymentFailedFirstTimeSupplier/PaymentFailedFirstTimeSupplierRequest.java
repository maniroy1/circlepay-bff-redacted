package com.tapup.user_bff.dto.sms.paymentFailedFirstTimeSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentFailedFirstTimeSupplierRequest {
    private String realTimeResponse;
    private List<PaymentFailedFirstTimeSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}