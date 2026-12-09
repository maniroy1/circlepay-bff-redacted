package com.tapup.user_bff.dto.setu.category;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SetuCategoryResponse {
    @JsonProperty("billerCount")
    private Integer billerCount;
    
    @JsonProperty("name")
    private String name;
} 