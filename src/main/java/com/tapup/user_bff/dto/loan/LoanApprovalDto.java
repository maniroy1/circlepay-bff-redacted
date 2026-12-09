package com.tapup.user_bff.dto.loan;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApprovalDto {
    
    private Long id;
    private Long loanId;
    private Boolean isApproved;
    private LocalDate lastApprovalDate;
    private String context;
    private String remarks;
    private Boolean isProcessed;
    private Date createdAt;
    private Date updatedAt;
    private Long version;
}