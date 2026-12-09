package com.tapup.user_bff.model.mongo;

import com.tapup.user_bff.app_enum.PartnerEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
//import org.springframework.data.mongodb.core.mapping.Document;
//import org.springframework.data.mongodb.core.mapping.Field;
//import org.springframework.data.mongodb.core.mapping.FieldType;
//import org.springframework.data.mongodb.core.mapping.MongoId;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
//@Document(collection = "subscription_details")
public class SubscriptionDetails {

//    @MongoId(FieldType.OBJECT_ID)
//    private String id;

    private String cfSubscriptionId;

    private String paymentPartner;

    private String subscriptionId;

    private String planId;

    private String subscriptionSessionId;

    private String status;


    // old api response
    private String authLink;


    private String decentroTransactionId;
    private String decentroReferenceId;
    private String decentroMandateId;
    private Map<String, String> decentroMandateLinks;

}
