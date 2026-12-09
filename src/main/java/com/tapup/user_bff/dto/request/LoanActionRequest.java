package com.tapup.user_bff.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoanActionRequest {
    
    private List<Long> loanIds; // List of loan IDs for bulk operations
    private String action; // APPROVE or REJECT
}