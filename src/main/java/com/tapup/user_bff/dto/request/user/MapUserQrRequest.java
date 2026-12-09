package com.tapup.user_bff.dto.request.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MapUserQrRequest {

    String qrCode;
    String phoneNumber;
}
