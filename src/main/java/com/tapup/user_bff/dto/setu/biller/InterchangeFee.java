package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class InterchangeFee {
    @JsonProperty("feeCode")
    private String feeCode;
    
    @JsonProperty("feeDesc")
    private String feeDesc;
    
    @JsonProperty("feeDirection")
    private String feeDirection;
    
    @JsonProperty("interchangeFeeDetails")
    private InterchangeFeeDetails interchangeFeeDetails;
}

@Data
class InterchangeFeeDetails {
    @JsonProperty("effctvFrom")
    private String effctvFrom;
    
    @JsonProperty("effctvTo")
    private String effctvTo;
    
    @JsonProperty("flatFee")
    private Integer flatFee;
    
    @JsonProperty("percentFee")
    private Integer percentFee;
    
    @JsonProperty("tranAmtRangeMax")
    private Long tranAmtRangeMax;
    
    @JsonProperty("tranAmtRangeMin")
    private Long tranAmtRangeMin;
} 