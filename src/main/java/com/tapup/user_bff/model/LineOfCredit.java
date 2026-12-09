package com.tapup.user_bff.model;

import com.tapup.user_bff.app_enum.LineOfCreditStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "Line_of_credit")
public class LineOfCredit extends Base {

    @Column(precision = 10, scale = 2)
    private BigDecimal creditLimit;

    private Long lenderId;
    private Long borrowerId;

    @Temporal(TemporalType.TIMESTAMP)
    private Date expirationDate;

    private String status; // LineOfCreditStatus Enum

    private String email;

}
