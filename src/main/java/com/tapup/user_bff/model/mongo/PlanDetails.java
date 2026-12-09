package com.tapup.user_bff.model.mongo;

import com.tapup.user_bff.app_enum.PartnerEnum;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
//import org.springframework.data.mongodb.core.mapping.Document;
//import org.springframework.data.mongodb.core.mapping.Field;
//import org.springframework.data.mongodb.core.mapping.FieldType;
//import org.springframework.data.mongodb.core.mapping.MongoId;

import java.util.Date;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
//@Document(collection = "plan_details")
public class PlanDetails {

//    @MongoId(FieldType.OBJECT_ID)
//    private String id;

//    @Field(targetType = FieldType.STRING)
    private PartnerEnum paymentPartner;

    private String planId;

    private String planName;

    private String type;

    private String currency;

    private Double maxAmount;

    private Integer maxCycles;

    private String description;

    private Boolean isActive;

    @Temporal(TemporalType.TIMESTAMP)
    private Date addedOn;

    private Date createdAt;

    private Date updatedAt;

}
