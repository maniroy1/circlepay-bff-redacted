package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.OtpActionEnum;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.*;

import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "otp_action")
public class OtpAction extends Base {

    private String phoneNumber;
    private String otp;

    private String email;

    @Enumerated(EnumType.STRING)
    private OtpActionEnum otpActionEnum;

}
