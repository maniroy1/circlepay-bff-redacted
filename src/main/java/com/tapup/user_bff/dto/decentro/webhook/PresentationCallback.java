package com.tapup.user_bff.dto.decentro.webhook;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class PresentationCallback {

    @JsonProperty("presentation_status")
    private String presentationStatus;

    @JsonProperty("presentation_status_description")
    private String presentationStatusDescription;

    @JsonProperty("notification_sequence_id")
    private String notificationSequenceId;

    @JsonProperty("remaining_representation_attempts")
    private int remainingRepresentationAttempts;

    @JsonProperty("presentation_auth_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime presentationAuthTimestamp;

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("callback_attempt")
    private int callbackAttempt;

    @JsonProperty("callback_txn_id")
    private String callbackTxnId;

    @JsonProperty("consumer_urn")
    private String consumerUrn;

    @JsonProperty("callback_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime callbackTimestamp;

    @JsonProperty("original_callback_txn_id")
    private String originalCallbackTxnId;

    @JsonProperty("reference_id")
    private String referenceId;

    @JsonProperty("status_description")
    private String statusDescription;

    @JsonProperty("error_key")
    private String errorKey;

    @JsonProperty("bank_reference_number")
    private String bankReferenceNumber;

    @JsonProperty("npci_txn_id")
    private String npciTxnId;

    @JsonProperty("payer_vpa")
    private String payerVpa;

    @JsonProperty("decentro_mandate_id")
    private String decentroMandateId;

    @JsonProperty("amount")
    private String amount;

    @JsonProperty("amount_rule")
    private String amountRule;

    @JsonProperty("payer_name")
    private String payerName;

    @JsonProperty("payee_name")
    private String payeeName;

    @JsonProperty("next_debit_date")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime nextDebitDate;

    @JsonProperty("mandate_name")
    private String mandateName;

    @JsonProperty("frequency")
    private String frequency;

    @JsonProperty("start_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @JsonProperty("end_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    @JsonProperty("presentation_summary")
    private PresentationSummary presentationSummary;

    @JsonProperty("block_fund")
    private boolean blockFund;

    @JsonProperty("is_revocable")
    private boolean isRevocable;

    @JsonProperty("last_action")
    private String lastAction;

    @JsonProperty("last_action_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime lastActionTimestamp;

    @Data
    public static class PresentationSummary {

        @JsonProperty("total")
        private int total;

        @JsonProperty("success")
        private int success;

        @JsonProperty("failed")
        private int failed;

        @JsonProperty("skipped")
        private int skipped;

        @JsonProperty("remaining")
        private int remaining;
    }
}
