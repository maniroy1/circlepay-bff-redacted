package com.tapup.user_bff.dto.cashfree.request.newRequest;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreatePaymentNewRequest {

    @JsonProperty("subscription_id")
    private String subscriptionId;

    @JsonProperty("payment_id")
    private String paymentId;

    @JsonProperty("payment_amount")
    private BigDecimal paymentAmount;

    @JsonProperty("payment_schedule_date")
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ssXXX")
    private OffsetDateTime paymentScheduleDate;

    @JsonProperty("payment_remarks")
    private String paymentRemarks;

    @JsonProperty("payment_type")
    private String paymentType;

}
