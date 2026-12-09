package com.tapup.user_bff.dto.circlepayadmin;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTrackerDto {
    private Long id;
    private Long userId;
    private String url;
    private String urlConstant;
    private String longitude;
    private String latitude;
}
