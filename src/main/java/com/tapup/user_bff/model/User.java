package com.tapup.user_bff.model;


import com.tapup.user_bff.security.security_enum.UserRole;
import jakarta.persistence.*;
import lombok.*;


@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "users", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"phone_number", "is_active"})
})
public class User extends Base{

    private String firstName;
    private String lastName;
    private String userName;

    @Column(name = "phone_number")
    private String phoneNumber;
    private String password;

    private String email;
    private String pan;
    private String aadhar;

    private String address;

    private String businessName;

    @Enumerated(EnumType.STRING)
    private UserRole userRole;

    @Column(name = "data", columnDefinition = "TEXT")
    private String data;

    private Boolean isBusiness;
    private String category;

    private String beneficiaryAccountName;
    private String beneficiaryAccountNumber;
    private String beneficiaryIfscCode;
    private String beneficiaryBankName;

    private String userReference;
    private String userCode;

    @Column(name = "is_gmail_authorized")
    private Boolean isGmailAuthorized = false;

    private Long ownerId;

    @Column(name = "is_owner")
    private Boolean isOwner = false;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "is_verified")
    private Boolean isVerified = false;

    @Column(name = "block_search_by_phone")
    private Boolean blockSearchByPhone = false;

    @Column(name = "mandatory_remarks")
    private Boolean mandatoryRemarks = false;

    @Column(name = "agent")
    private Boolean agent = false;

}
