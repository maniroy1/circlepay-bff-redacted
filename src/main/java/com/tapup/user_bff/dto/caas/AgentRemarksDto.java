package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AgentRemarksDto {

    private Long id;
    private Long agentId;
    private String remarks;
    private Long collectionRetailerDetailId;
    private String latitude;
    private String longitude;
    private Date createdAt;

}