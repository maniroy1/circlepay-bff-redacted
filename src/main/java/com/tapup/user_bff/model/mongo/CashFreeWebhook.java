package com.tapup.user_bff.model.mongo;

import com.tapup.user_bff.dto.cashfree.response.WebhookRequest;
import com.tapup.user_bff.dto.cashfree.webhook.WebhookResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
//import org.springframework.data.mongodb.core.mapping.Document;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
//@Document(collection = "cash_free_webhook")
public class CashFreeWebhook {
    private WebhookRequest data;

    private WebhookResponse response;

    private String event_time;
    private String type;
}

