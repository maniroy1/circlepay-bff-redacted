package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateCollectionLedgerRequest {

    private String modeOfPayment;
    private String referenceNo;
    private Double amount;
    private Long collectionRetailerDetailId;
    private String documentUrl;

}