package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.cashfree.response.newResponse.NachAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewLinkAuthResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.NewQRAuthResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ScheduleResponse {
    private Long loanId;
    private String authLink;
    private Long locId;


    private NewQRAuthResponse.DataPayload qrDetails;

    private NewLinkAuthResponse.DataDetails linkDetails;

    private String key;
    private String authKey;

    private String partner;

    private Map<String, String> decentroMandateLinks;

    private Boolean isNash;
    private Boolean isNashActive;
    private String redirectUrl;
    
    // eNACH specific fields
    private NachAuthResponse.Data.Payload npciPayload;
    private String cfPaymentId;
    private String paymentStatus;
}
