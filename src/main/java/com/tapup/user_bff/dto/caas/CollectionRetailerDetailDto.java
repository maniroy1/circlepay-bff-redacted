package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CollectionRetailerDetailDto {

    private Long id;
    private Long lenderId;
    private Long borrowerId;
    private String borrowerOwnBusinessName;
    private String borrowerBusinessName;
    private String borrowerOwnerPhoneNumber;
    private String borrowerPhoneNumber;
    private String borrowerName;
    private String lenderName;
    private String lenderPhoneNumber;
    private String tenor;
    private Integer installments;
    private Integer payAfter;
    private String partyCode;
    private String address;
    private Double totalAmount;
    private String remarks;
    private String longitude;
    private String latitude;
    private Double distance; // Distance in kilometers from logged-in user's location
    private Date createdAt;
    private Date updatedAt;
    private List<CollectionDataDto> collectionDataList;

    private Boolean completed;
    private String statusText;
    private String coordinateConfidence; // HIGH, MEDIUM, LOW, NONE - indicates if agent should trust coordinates
}