package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class H3RetailerGroupDto {

    private String h3CellId;
    private Double centroidLat;
    private Double centroidLng;
    private Integer retailerCount;
    private Integer verifiedCount;
    private String confidence;
    private List<RetailerSummary> retailers;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class RetailerSummary {
        private Long id;
        private String borrowerBusinessName;
        private String address;
        private String latitude;
        private String longitude;
        private String coordinateConfidence;
        private Long lenderId;
        private String lenderName;
    }

}