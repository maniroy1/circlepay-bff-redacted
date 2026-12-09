package com.tapup.user_bff.dto.society;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SocietyFlatsDto {

    private Long societyFlatId;
    private String flatNumber;
    private String block;
    private Integer maintenanceFees;

    private Long tenantId;
    private String tenantName;

}
