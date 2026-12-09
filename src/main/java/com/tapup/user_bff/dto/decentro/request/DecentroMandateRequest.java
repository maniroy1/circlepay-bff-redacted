package com.tapup.user_bff.dto.decentro.request;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DecentroMandateRequest {

    private String reference_id;

    private String consumer_urn;

    private String mandate_name;

    private double amount;

    private int default_amount;

    private String frequency;

    private String amount_rule;

    private String start_date;

    private String end_date;

    private int expiry_time;

    private String purpose_message;

    private boolean generate_psp_uri;

}
