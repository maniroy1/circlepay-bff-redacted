package com.tapup.user_bff.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NachConnectRequest {
    private String email;
    private String requestType; // qrcode or link
}