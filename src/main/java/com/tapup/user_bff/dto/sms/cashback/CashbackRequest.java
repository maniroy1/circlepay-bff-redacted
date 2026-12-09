package com.tapup.user_bff.dto.sms.cashback;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class CashbackRequest {
    private String realTimeResponse;
    private List<CashbackRecipients> recipients;
    private String template_id;
    private String short_url;
}