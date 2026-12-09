package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_utility_bill")
public class UserUtilityBill extends  Base{

    @Column(name = "utility_bill_attribute_id")
    private Long utilityBillAttributeId;

    @Column(name = "bill_category_id")
    private Long billCategoryId;

    @Column(name = "customer_params", columnDefinition = "TEXT")
    private String customerParams;

    @Column(name = "loan_id")
    private Long loanId;

    @Column(name = "user_id")
    private Long userId;
}