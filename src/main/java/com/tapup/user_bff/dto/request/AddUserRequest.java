package com.tapup.user_bff.dto.request;

import com.tapup.user_bff.security.security_enum.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AddUserRequest {

    private String firstName;
    private String lastName;
    private String phoneNumber;
    private String email;
    private UserRole userRole;
}