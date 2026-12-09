package com.tapup.user_bff.model.caas;

import com.tapup.user_bff.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.*;

import java.util.Date;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "verified_zone", indexes = {
    @Index(name = "idx_verified_zone_h3", columnList = "h3_cell_id")
})
public class VerifiedZone extends Base {

    @Column(name = "h3_cell_id", unique = true, nullable = false, length = 20)
    private String h3CellId;

    @Column(name = "resolution")
    private Integer resolution = 7;

    @Column(name = "verified_retailer_count")
    private Integer verifiedRetailerCount = 0;

    @Column(name = "last_verified_at")
    private Date lastVerifiedAt;

    @Column(name = "centroid_lat")
    private Double centroidLat;

    @Column(name = "centroid_lng")
    private Double centroidLng;

}