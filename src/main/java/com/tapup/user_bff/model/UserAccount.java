package com.tapup.user_bff.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_account")
public class UserAccount extends Base {

    private String userName;
    private String email;
    private String password;
    private String userType;
    private Long userId;

}
