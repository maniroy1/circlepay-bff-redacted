package com.tapup.user_bff.security.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
public class RegistrationRequest {

    private String firstName;

    private String lastName;

    @Email(message = "{registration_email_is_not_valid}")
    private String email;

    @NotEmpty(message = "{registration_userType_not_empty}")
    private String userType;
}
