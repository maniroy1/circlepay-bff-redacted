package com.tapup.user_bff.dto.sms.mandateSettledByCashSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateSettledByCashSupplierRequest {
    private String realTimeResponse;
    private List<MandateSettledByCashSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}