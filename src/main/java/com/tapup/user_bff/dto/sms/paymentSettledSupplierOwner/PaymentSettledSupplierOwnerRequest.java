package com.tapup.user_bff.dto.sms.paymentSettledSupplierOwner;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PaymentSettledSupplierOwnerRequest {
    private String realTimeResponse;
    private List<PaymentSettledSupplierOwnerRecipients> recipients;
    private String template_id;
    private String short_url;
}