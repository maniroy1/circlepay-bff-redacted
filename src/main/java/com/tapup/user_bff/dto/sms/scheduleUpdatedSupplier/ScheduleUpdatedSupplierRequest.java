package com.tapup.user_bff.dto.sms.scheduleUpdatedSupplier;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ScheduleUpdatedSupplierRequest {
    private String realTimeResponse;
    private List<ScheduleUpdatedSupplierRecipients> recipients;
    private String template_id;
    private String short_url;
}