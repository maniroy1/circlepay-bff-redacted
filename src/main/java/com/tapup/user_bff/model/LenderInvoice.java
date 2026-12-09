package com.tapup.user_bff.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "lender_invoice")
public class LenderInvoice extends Base {

    private Long lenderId;
    private String invoiceUrl;
    private String invoiceNumber;
    private String borrowerPhoneNumber;
    private String borrowerBusinessName;
    private String invoiceDate;
    private BigDecimal invoiceAmount;
    private Long loanId;

    private String status;

}