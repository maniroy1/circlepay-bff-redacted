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
public class AgentCheckinDto {

    private Long id;
    private Long agentId;
    private Long collectionRetailerDetailId;
    private String latitude;
    private String longitude;
    private String systemRemarks;
    private Date createdAt;

}