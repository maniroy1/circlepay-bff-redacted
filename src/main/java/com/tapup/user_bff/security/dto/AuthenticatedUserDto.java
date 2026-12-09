package com.tapup.user_bff.security.dto;

import com.tapup.user_bff.security.security_enum.UserRole;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AuthenticatedUserDto {

    private String name;
    private String userName;
    private String password;
    private UserRole userRole;
}
