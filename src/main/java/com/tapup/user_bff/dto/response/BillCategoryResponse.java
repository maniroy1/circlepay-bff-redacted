package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillCategoryResponse {
    private Long id;
    private String name;
    private String code;
    private String description;
    private Boolean isActive;
    private Integer billerCount;
    private String billType;
    private String smallIconUrl;
    private String bannerUrl;
} 