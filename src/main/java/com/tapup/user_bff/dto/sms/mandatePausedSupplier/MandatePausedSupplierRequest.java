package com.tapup.user_bff.dto.sms.mandatePausedSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandatePausedSupplierRequest {
    private String realTimeResponse;
    private List<MandatePausedSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}