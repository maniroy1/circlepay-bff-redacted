package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "business_types")
public class BusinessType extends Base {

    @Column(nullable = false, length = 100)
    private String type;

    @Column(length = 500)
    private String description;

    @Column(unique = true, nullable = false, length = 50)
    private String identifier;
}