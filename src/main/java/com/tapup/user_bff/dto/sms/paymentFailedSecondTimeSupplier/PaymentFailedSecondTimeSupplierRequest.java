package com.tapup.user_bff.dto.sms.paymentFailedSecondTimeSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentFailedSecondTimeSupplierRequest {
    private String realTimeResponse;
    private List<PaymentFailedSecondTimeSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}