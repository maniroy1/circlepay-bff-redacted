package com.tapup.user_bff.dto.decentro.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MandateCallbackResponse {
    private String response_code;
}
