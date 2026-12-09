package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "lender_user_mapping")
public class LenderUserMapping extends Base {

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

}