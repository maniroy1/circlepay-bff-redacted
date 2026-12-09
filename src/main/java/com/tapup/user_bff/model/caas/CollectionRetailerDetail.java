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
@Table(name = "collection_retailer_detail")
public class CollectionRetailerDetail extends Base {

    @Column(name = "lender_id")
    private Long lenderId;

    @Column(name = "borrower_id")
    private Long borrowerId;

    @Column(name = "borrower_own_business_name")
    private String borrowerOwnBusinessName;

    @Column(name = "borrower_business_name")
    private String borrowerBusinessName;

    @Column(name = "borrower_phone_number")
    private String borrowerPhoneNumber;

    @Column(name = "borrower_owner_phone_number")
    private String borrowerOwnerPhoneNumber;

    @Column(name = "borrower_name")
    private String borrowerName;

    @Column(name = "lender_name")
    private String lenderName;

    @Column(name = "lender_phone_number")
    private String lenderPhoneNumber;

    @Column(name = "tenor")
    private String tenor;

    @Column(name = "installments")
    private Integer installments;

    @Column(name = "pay_after")
    private Integer payAfter;

    @Column(name = "party_code")
    private String partyCode;

    @Column(length = 500)
    private String address;

    @Column(name = "total_amount")
    private Double totalAmount;

    @Column(length = 500)
    private String remarks;

    @Column(name = "longitude")
    private String longitude;

    @Column(name = "latitude")
    private String latitude;

    @Column(length = 500)
    private String geoCodeFailureReason;

    @Column(name = "completed")
    private Boolean completed = false;


    @Column(name = "status")
    private String status;

    @Column(name = "h3_cell_id", length = 20)
    private String h3CellId;
}
