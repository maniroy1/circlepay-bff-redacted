package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@EqualsAndHashCode(callSuper = true)
@Table(name = "bill_category")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillCategory extends Base{
    
    private String name;  // e.g., "Electricity", "Water", "Gas"

    private String code;  // e.g., "ELECTRICITY", "WATER", "GAS"

    private String description;

    private Boolean isActive;

    private Integer billerCount;

    private String billType; // P2P, BBPS this value gets mapped to loans

    private String smallIconUrl;

    private String bannerUrl;
}