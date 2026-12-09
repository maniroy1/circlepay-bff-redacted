package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class CustomerParam {
    @JsonProperty("dataType")
    private String dataType;
    
    @JsonProperty("maxLength")
    private Integer maxLength;
    
    @JsonProperty("minLength")
    private Integer minLength;
    
    @JsonProperty("optional")
    private Boolean optional;
    
    @JsonProperty("paramName")
    private String paramName;
    
    @JsonProperty("regex")
    private String regex;
    
    @JsonProperty("values")
    private Object values;
    
    @JsonProperty("visibility")
    private Boolean visibility;
} 