package com.tapup.user_bff.dto.sms.mandateSettledByCashMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateSettledByCashMerchantRequest {
    private String realTimeResponse;
    private List<MandateSettledByCashMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}