package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_tracker")
public class UserTracker extends Base {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "url")
    private String url;

    @Column(name = "url_constant")
    private String urlConstant;

    @Column(name = "longitude")
    private String longitude;

    @Column(name = "latitude")
    private String latitude;
}