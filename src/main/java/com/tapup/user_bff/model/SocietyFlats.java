package com.tapup.user_bff.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "society_flats")
public class SocietyFlats extends Base {

    private Long societyId;
    private Long adminId;

    private String flatNumber;
    private String block;
    private Integer maintenanceFees;

    private Long tenantId;
    private String tenantName;
    private String tenantPrimaryPhone;

    private Long paymentSetupId;
}
