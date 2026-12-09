package com.tapup.user_bff.dto.sms.scheduleUpdatedMerchant;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ScheduleUpdatedMerchantRequest {
    private String realTimeResponse;
    private List<ScheduleUpdatedMerchantRecipients> recipients;
    private String template_id;
    private String short_url;
}