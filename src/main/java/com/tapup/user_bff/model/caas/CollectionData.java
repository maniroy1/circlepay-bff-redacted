package com.tapup.user_bff.model.caas;

import com.tapup.user_bff.model.Base;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "collection_data")
public class CollectionData extends Base {

    @Column(name = "collection_retailer_detail_id")
    private Long collectionRetailerDetailId;

    @Column(name = "lender_id")
    private Long lenderId;

    @Column(name = "bill_no")
    private String billNo;

    @Column(name = "bill_date")
    private LocalDate billDate;

    @Column(name = "bill_amount")
    private Double billAmount;

    @Column(name = "received_amount")
    private Double receivedAmount;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "collection_date")
    private LocalDate collectionDate;

    @Column(name = "remarks")
    private String remarks;

}