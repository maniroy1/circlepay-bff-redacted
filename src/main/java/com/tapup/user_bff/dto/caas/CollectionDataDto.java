package com.tapup.user_bff.dto.caas;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CollectionDataDto {

    private Long id;
    private Long collectionRetailerDetailId;
    private Long lenderId;
    private String billNo;
    private LocalDate billDate;
    private Double pendingAmount;
    private Double billAmount;
    private Double receivedAmount;
    private LocalDate dueDate;
    private LocalDate collectionDate;
    private String remarks;
    private Date createdAt;
    private Date updatedAt;
}