package com.tapup.user_bff.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserSettingsDto {

    private Long id;
    
    @Builder.Default
    private Boolean newCustomerRequireApproval = false;
    
    @Builder.Default
    private Boolean alwaysRequireApproval = false;
    
    @Builder.Default
    private Boolean autoApproval = true;
    
    @Builder.Default
    private Boolean firstPaymentNotification = false;
}