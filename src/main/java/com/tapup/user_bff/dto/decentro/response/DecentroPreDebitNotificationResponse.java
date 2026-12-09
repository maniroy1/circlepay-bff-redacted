package com.tapup.user_bff.dto.decentro.response;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class DecentroPreDebitNotificationResponse {

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("api_status")
    private String apiStatus;

    @JsonProperty("message")
    private String message;

    @JsonProperty("data")
    private NotificationData data;

    @JsonProperty("response_key")
    private String responseKey;

    @Data
    public static class NotificationData {

        @JsonProperty("notification_detail")
        private NotificationDetail notificationDetail;
    }

    @Data
    public static class NotificationDetail {

        @JsonProperty("notification_status")
        private String notificationStatus;

        @JsonProperty("presentation_sequence_id")
        private String presentationSequenceId;

        @JsonProperty("debit_date")
        private String debitDate; // Keeping as String because of format mismatch (e.g., "Feb 16, 2025, 12:00:00 AM")

        @JsonProperty("decentro_mandate_id")
        private String decentroMandateId;

        @JsonProperty("amount")
        private String amount;
    }
}
