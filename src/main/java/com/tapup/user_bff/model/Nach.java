package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "nach")
public class Nach extends Base {

    private String status;  // ACTIVE, CANCELLED, EXPIRED, INITIATED

    private Long userId;

    private String planId;
    private String subscriptionId;

    private Integer subRefId;

    @Enumerated(EnumType.STRING)
    private PartnerEnum partner;

    @Column(columnDefinition = "TEXT")
    private String qrAuthData;

    @Column(columnDefinition = "TEXT")
    private String linkAuthData;

    @Column(unique = true)
    private String key;
}