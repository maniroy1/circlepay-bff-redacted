package com.tapup.user_bff.dto.otp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Msg91Request {

    private String template_id;
    private String short_url;
    private String realTimeResponse;
    private List<Msg91OtpRecipients> recipients = new ArrayList<>();
}
