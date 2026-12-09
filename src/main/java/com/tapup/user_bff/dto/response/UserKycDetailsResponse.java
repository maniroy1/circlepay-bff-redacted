package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserKycDetailsResponse {
    
    private Long id;
    private Long businessTypeId;
    private Long businessKycMasterId;
    private String businessKycIdentifier;
    private String signedUrl;
    private String text;
    private String status;
}