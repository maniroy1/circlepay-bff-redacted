package com.tapup.user_bff.model.caas;

import com.tapup.user_bff.model.Base;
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
@Table(name = "agent_remarks")
public class AgentRemarks extends Base {

    @Column(name = "agent_id")
    private Long agentId;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @Column(name = "collection_retailer_detail_id")
    private Long collectionRetailerDetailId;

    @Column(name = "latitude")
    private String latitude;

    @Column(name = "longitude")
    private String longitude;

}