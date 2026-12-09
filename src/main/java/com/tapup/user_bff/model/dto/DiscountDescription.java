package com.tapup.user_bff.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DiscountDescription {

    private String name;
    private String header;
    private String parentDescription;
    private String childDescription;
    Map<Integer, Double> installmentDiscount = new HashMap<>();

}
