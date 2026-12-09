package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.model.BusinessKycMaster;
import com.tapup.user_bff.model.BusinessType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BusinessTypeWithKycResponse {

    private Long id;
    private String type;
    private String description;
    private String identifier;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<BusinessKycMaster> businessKycMasters;

    public static BusinessTypeWithKycResponse fromBusinessType(BusinessType businessType, List<BusinessKycMaster> businessKycMasters) {
        return BusinessTypeWithKycResponse.builder()
                .id(businessType.getId())
                .type(businessType.getType())
                .description(businessType.getDescription())
                .identifier(businessType.getIdentifier())
                .businessKycMasters(businessKycMasters)
                .build();
    }
}