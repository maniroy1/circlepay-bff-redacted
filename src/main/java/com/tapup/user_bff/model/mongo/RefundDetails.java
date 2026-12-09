package com.tapup.user_bff.model.mongo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
//import org.springframework.data.mongodb.core.mapping.Document;
//import org.springframework.data.mongodb.core.mapping.FieldType;
//import org.springframework.data.mongodb.core.mapping.MongoId;

@Builder
@Data
@NoArgsConstructor
@AllArgsConstructor
//@Document(collection = "refund_details")
public class RefundDetails {

//    @MongoId(FieldType.OBJECT_ID)
//    private String id;

    private String subRefundId;
    private String merchantRefundId;
    private Integer paymentId;
    private Integer subReferenceId;
    private Integer refundAmount;
    private String refundStatus;

}
