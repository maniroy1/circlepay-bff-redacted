package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class SetuBillerResponse {
    @JsonProperty("bbpsUpdateTimestamp")
    private OffsetDateTime bbpsUpdateTimestamp;
    
    @JsonProperty("billerAdditionalInfo")
    private List<BillerAdditionalInfo> billerAdditionalInfo;
    
    @JsonProperty("billerAdditionalInfoPayment")
    private List<BillerAdditionalInfo> billerAdditionalInfoPayment;
    
    @JsonProperty("categoryName")
    private String categoryName;
    
    @JsonProperty("country")
    private String country;
    
    @JsonProperty("coverage")
    private String coverage;
    
    @JsonProperty("createdAt")
    private OffsetDateTime createdAt;
    
    @JsonProperty("customerParams")
    private List<CustomerParam> customerParams;
    
    @JsonProperty("customerParamsGroups")
    private List<List<String>> customerParamsGroups;
    
    @JsonProperty("enforcesSameDayFetchPay")
    private Boolean enforcesSameDayFetchPay;
    
    @JsonProperty("exactness")
    private String exactness;
    
    @JsonProperty("fetchApiType")
    private String fetchApiType;
    
    @JsonProperty("id")
    private String id;
    
    @JsonProperty("interchangeFee")
    private List<InterchangeFee> interchangeFee;
    
    @JsonProperty("modifiedAt")
    private OffsetDateTime modifiedAt;
    
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("payWithoutFetchAllowed")
    private Boolean payWithoutFetchAllowed;
    
    @JsonProperty("paymentChannels")
    private List<PaymentChannel> paymentChannels;
    
    @JsonProperty("paymentModes")
    private List<PaymentMode> paymentModes;
    
    @JsonProperty("responseType")
    private String responseType;
    
    @JsonProperty("selectionType")
    private String selectionType;
    
    @JsonProperty("state")
    private String state;
    
    @JsonProperty("supportsPendingStatus")
    private Boolean supportsPendingStatus;

    @Data
    public static class BillerAdditionalInfo {
        @JsonProperty("dataType")
        private String dataType;

        @JsonProperty("optional")
        private boolean optional;

        @JsonProperty("paramName")
        private String paramName;
    }
} 