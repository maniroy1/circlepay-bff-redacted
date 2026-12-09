package com.tapup.user_bff.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserKycDetailsRequest {

    @NotNull(message = "Business type ID is required")
    private Long businessTypeId;

    @NotNull(message = "Business KYC master ID is required")
    private Long businessKycMasterId;

    @NotBlank(message = "Business KYC identifier is required")
    @Size(max = 100, message = "Business KYC identifier cannot exceed 100 characters")
    private String businessKycIdentifier;

    @Size(max = 2000, message = "Text cannot exceed 2000 characters")
    private String text;
}