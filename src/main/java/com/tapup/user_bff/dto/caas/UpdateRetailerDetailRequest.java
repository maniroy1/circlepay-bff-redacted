package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateRetailerDetailRequest {

    private Long collectionRetailerDetailId;
    private String latitude;
    private String longitude;
    private String address;

}