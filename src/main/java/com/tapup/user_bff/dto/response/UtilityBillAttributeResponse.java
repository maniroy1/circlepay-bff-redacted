package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilityBillAttributeResponse {
    private Long id;
    private Long billCategoryId;
    private String billerName;
    private String setuId;
    private String setuBillerJson;
    private String consumerParams;
    private Integer displayOrder;
} 