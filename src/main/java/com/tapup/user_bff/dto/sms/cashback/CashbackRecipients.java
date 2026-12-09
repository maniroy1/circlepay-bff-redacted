package com.tapup.user_bff.dto.sms.cashback;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CashbackRecipients {
    private String mobiles;
    private String var1;
}