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
public class CollectionLedgerDto {

    private Long id;
    private Long agentId;
    private String modeOfPayment;
    private Double amount;
    private String referenceNo;
    private Long collectionRetailerDetailId;
    private String documentUrl;
    private String publicDocumentUrl;
    private Date createdAt;
    private Date updatedAt;

}