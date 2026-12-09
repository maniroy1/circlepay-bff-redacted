package com.tapup.user_bff.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "installment_discount")
public class InstallmentDiscount extends Base implements Comparable<InstallmentDiscount>{

    private Long loanId;
    private Integer installmentNumber;
    private Double discountAmount;
    private Boolean isApplied;

    @Override
    public int compareTo(InstallmentDiscount o) {
        return  getInstallmentNumber().compareTo(o.getInstallmentNumber());
    }
}
