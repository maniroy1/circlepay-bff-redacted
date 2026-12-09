package com.tapup.user_bff.dto.cashfree.webhook;

import com.tapup.user_bff.dto.cashfree.response.WebhookRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SubscriptionWebhookDto {

    private WebhookRequest data;
    private String event_time;
    private String type;

}
