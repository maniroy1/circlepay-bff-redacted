package com.tapup.user_bff.dto.sms.paymentPaidSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentPaidSupplierRequest {
    private String realTimeResponse;
    private List<PaymentPaidSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}