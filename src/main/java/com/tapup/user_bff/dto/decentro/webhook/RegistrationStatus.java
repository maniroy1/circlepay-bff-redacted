package com.tapup.user_bff.dto.decentro.webhook;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class RegistrationStatus {

    @JsonProperty("mandate_status")
    private String mandateStatus;

    @JsonProperty("mandate_status_description")
    private String mandateStatusDescription;

    @JsonProperty("mandate_attempt_status")
    private String mandateAttemptStatus;

    @JsonProperty("mandate_attempt_status_description")
    private String mandateAttemptStatusDescription;

    @JsonProperty("decentro_txn_id")
    private String decentroTxnId;

    @JsonProperty("callback_attempt")
    private int callbackAttempt;

    @JsonProperty("callback_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime callbackTimestamp;

    @JsonProperty("consumer_urn")
    private String consumerUrn;

    @JsonProperty("reference_id")
    private String referenceId;

    @JsonProperty("mandate_creation_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime mandateCreationTimestamp;

    @JsonProperty("bank_reference_number")
    private String bankReferenceNumber;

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
    private String startDate;  // Keeping as String to avoid parsing errors

    @JsonProperty("end_date")
    private String endDate;    // Keeping as String to avoid parsing errors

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

    @JsonProperty("last_action_auth_timestamp")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSSSSS")
    private LocalDateTime lastActionAuthTimestamp;

    @JsonProperty("npci_transaction_id")
    private String npciTransactionId;

    @JsonProperty("original_callback_txn_id")
    private String originalCallbackTxnId;

    @JsonProperty("callback_txn_id")
    private String callbackTxnId;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    @EqualsAndHashCode
    public static class PresentationSummary {
        private int total;
        private int success;
        private int failed;
        private int skipped;
        private int remaining;
    }
}

