package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_kyc_details")
public class UserKycDetails extends Base {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "business_type_id", nullable = false)
    private Long businessTypeId;

    @Column(name = "business_kyc_master_id", nullable = false)
    private Long businessKycMasterId;

    @Column(name = "business_kyc_identifier", nullable = false, length = 100)
    private String businessKycIdentifier;

    @Column(name = "url", length = 500)
    private String url;

    @Column(name = "text", columnDefinition = "TEXT")
    private String text;

    @Column(name = "status", length = 50, nullable = false)
    @Builder.Default
    private String status = "PENDING";
}