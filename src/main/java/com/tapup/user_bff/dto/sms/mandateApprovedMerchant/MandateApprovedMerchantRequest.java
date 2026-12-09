package com.tapup.user_bff.dto.sms.mandateApprovedMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateApprovedMerchantRequest {
    private String realTimeResponse;
    private List<MandateApprovedMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}