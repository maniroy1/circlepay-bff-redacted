package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "loan_approval")
public class LoanApproval extends Base {

    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    @Column(name = "is_approved")
    private Boolean isApproved;

    @Column(name = "last_approval_date")
    private LocalDate lastApprovalDate;

    @Column(name = "action_date")
    private LocalDate actionDate;

    @Column(name = "context")
    private String context;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "is_processed")
    private Boolean isProcessed;
}