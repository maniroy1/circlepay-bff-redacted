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
@Table(name = "lender_invoice_prompt")
public class LenderInvoicePrompt extends Base {

    private Long lenderId;

    @Column(length = 2500)
    private String prompt;

}