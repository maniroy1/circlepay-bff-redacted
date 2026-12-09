package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "business_kyc_masters")
public class BusinessKycMaster extends Base {

    @Column(name = "business_type_id", nullable = false)
    private Long businessTypeId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 50)
    private String category;

    @Column(length = 50)
    private String identifier;

    @Column(length = 50)
    private String type;
}