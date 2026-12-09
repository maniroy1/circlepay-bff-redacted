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
@Table(name = "agent_checkin")
public class AgentCheckin extends Base {

    @Column(name = "agent_id")
    private Long agentId;

    @Column(name = "collection_retailer_detail_id")
    private Long collectionRetailerDetailId;

    @Column(name = "latitude")
    private String latitude;

    @Column(name = "longitude")
    private String longitude;

    @Column(name = "system_remarks")
    private String systemRemarks;

}