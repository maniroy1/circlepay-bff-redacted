package com.tapup.user_bff.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "society_details")
public class SocietyDetails extends Base {
    private Long adminId;
    private Integer totalFlats;
    private String societyName;
    private String address;

    @Column(precision = 10, scale = 2)
    private BigDecimal totalBudget;

    @Column(precision = 10, scale = 2)
    private BigDecimal usedBudget;

    private Integer minReward;

    private Integer maxReward;

    private Integer onboardedUsers;
}
