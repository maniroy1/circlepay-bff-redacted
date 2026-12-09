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
@Table(name = "decentro_tracker")
public class DecentroTracker extends Base {

    private String referenceId;

    private String decentroTransactionId;

    private String decentroAction;

    private String status;


    private Long loanId;
    private Long repaymentScheduleId;

    @Column(name = "data", columnDefinition = "TEXT")
    private String data;


}
