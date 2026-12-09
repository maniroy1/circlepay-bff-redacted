package com.tapup.user_bff.model.dto;

import com.beust.ah.A;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MembershipConfig {

    private String code;
    private String name;
    private String suffix;
    private Double value;
    private Integer order;
    private Integer discount;



    List<DiscountDescription> discountDescriptionList = new ArrayList<>();

}
