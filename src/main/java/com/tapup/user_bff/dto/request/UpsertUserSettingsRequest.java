package com.tapup.user_bff.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpsertUserSettingsRequest {

    private Long userSettingsId;

    private Boolean newCustomerRequireApproval;
    private Boolean alwaysRequireApproval;
    private Boolean autoApproval;

    private Boolean firstPaymentNotification;
}