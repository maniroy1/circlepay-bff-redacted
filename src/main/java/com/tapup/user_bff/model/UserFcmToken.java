package com.tapup.user_bff.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_fcm_token")
public class UserFcmToken extends Base {

    private Long userId;

    @Column(unique = true)
    private String deviceId;

    private String token;

}
