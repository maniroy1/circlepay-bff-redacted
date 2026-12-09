package com.tapup.user_bff.dto.user;

import com.tapup.user_bff.model.dto.UserData;
import com.tapup.user_bff.security.security_enum.UserRole;
import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDto {

    private Long id;
    private String firstName;
    private String lastName;
    private String userName;
    private String phoneNumber;
    private String password;
    private String email;
    private String pan;
    private String aadhar;
    private UserRole userRole;
    private UserData userData;
    private Boolean isBusiness;
    private String category;
    private Boolean isPostPaid;

    private String businessName;
    private String address;

    private String beneficiaryAccountName;
    private String beneficiaryAccountNumber;
    private String beneficiaryIfscCode;
    private String beneficiaryBankName;


    private String borrowerBusinessName;

    private Boolean isVerified;

    private String tenor;
    private Integer installments;
    private Integer payAfter;

    private Long lenderUserMappingId;

    private Boolean blockSearchByPhone;

    private Boolean mandatoryRemarks;

    private Boolean agent;

}
