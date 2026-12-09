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
@Table(name = "collection_ledger")
public class CollectionLedger extends Base {

    @Column(name = "agent_id")
    private Long agentId;

    @Column(name = "mode_of_payment")
    private String modeOfPayment;

    @Column(name = "amount")
    private Double amount;

    @Column(name = "reference_no")
    private String referenceNo;

    @Column(name = "collection_retailer_detail_id")
    private Long collectionRetailerDetailId;

    @Column(name = "document_url")
    private String documentUrl;

}