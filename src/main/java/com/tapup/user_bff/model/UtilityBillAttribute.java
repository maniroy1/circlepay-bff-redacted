package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@EqualsAndHashCode(callSuper = true)
@Table(name = "utility_bill_attribute")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilityBillAttribute extends Base{
    
    @Column(name = "bill_category_id")
    private Long billCategoryId;

    @Column(name = "biller_name")
    private String billerName;

    @Column(name = "setu_id")
    private String setuId;

    @Column(name = "setu_biller_json", columnDefinition = "TEXT")
    private String setuBillerJson;

    @Column(name = "consumer_params", columnDefinition = "TEXT")
    private String consumerParams;

    @Column(name = "display_order")
    private Integer displayOrder;
}