package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_setting_tracker")
public class UserSettingTracker extends Base {

    @Column(name = "user_settings_id", nullable = false)
    private Long userSettingsId;

    @Column(name = "actor_id", nullable = false)
    private Long actorId;

    @Column(name = "action", nullable = false)
    private String action; // CREATE, UPDATE

    @Column(name = "old_settings_json", columnDefinition = "TEXT")
    private String oldSettingsJson;

    @Column(name = "new_settings_json", columnDefinition = "TEXT")
    private String newSettingsJson;

    @ManyToOne
    @JoinColumn(name = "user_settings_id", insertable = false, updatable = false)
    private UserSettings userSettings;

    @ManyToOne
    @JoinColumn(name = "actor_id", insertable = false, updatable = false)
    private User actor;
}