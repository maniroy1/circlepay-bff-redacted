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
@Table(name = "user_qr_mapping")
public class UserQrMapping extends Base {

    private Long userId;

    @Column(unique = true)
    private String reference;

    private Boolean isActive;

    private Long societyId;

}
