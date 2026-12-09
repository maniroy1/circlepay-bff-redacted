package com.tapup.user_bff.dto.sms.mandateCancelledByMerchantTpapSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateCancelledByMerchantTpapSupplierRequest {
    private String realTimeResponse;
    private List<MandateCancelledByMerchantTpapSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}