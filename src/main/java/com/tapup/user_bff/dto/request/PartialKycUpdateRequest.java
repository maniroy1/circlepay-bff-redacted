package com.tapup.user_bff.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PartialKycUpdateRequest {
    @NotNull(message = "First Name can not be null")
    private String firstName;
    @NotEmpty
    private String lastName;
    @NotEmpty
    private String email;

    private Boolean isBusiness;
    private String category;

    private String businessName;
}
