package com.tapup.user_bff.dto.sms.preDebitMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PreDebitMerchantRequest {
    private String realTimeResponse;
    private List<PreDebitMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}