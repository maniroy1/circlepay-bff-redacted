package com.tapup.user_bff.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SupplierQRDTO {

    private String name;
    private String referenceId;
    private String qrCodeFileName;

}
