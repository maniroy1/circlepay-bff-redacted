package com.tapup.user_bff.dto.otp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Msg91OtpRecipients {

    private String mobiles;
    private String var1;
    private String var2;

}
