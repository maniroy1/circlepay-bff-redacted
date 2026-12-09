package com.tapup.user_bff.dto.sms.mandateCreationBuyer;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MandateCreationBuyerRequest {
    private String realTimeResponse;
    private List<MandateCreationBuyerRecipients> recipients;
    private String template_id;
    private String short_url;
}