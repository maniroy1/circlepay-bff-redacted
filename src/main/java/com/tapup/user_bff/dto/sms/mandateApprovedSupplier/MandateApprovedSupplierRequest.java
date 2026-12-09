package com.tapup.user_bff.dto.sms.mandateApprovedSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateApprovedSupplierRequest {
    private String realTimeResponse;
    private List<MandateApprovedSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}