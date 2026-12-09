package com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateCancelledByMerchantTpapMerchantRequest {
    private String realTimeResponse;
    private List<MandateCancelledByMerchantTpapMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}