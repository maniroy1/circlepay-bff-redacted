package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "app_info")
public class AppInfo extends Base {

    @Column(nullable = false, name = "app_version")
    private String appVersion;

    @Column(nullable = true, name = "app_version_code")
    private String appVersionCode;

    @Column(nullable = false)
    private String osType;

    @Column(nullable = false)
    private Boolean active;
}