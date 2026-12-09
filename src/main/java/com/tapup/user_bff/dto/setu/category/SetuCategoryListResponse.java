package com.tapup.user_bff.dto.setu.category;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class SetuCategoryListResponse {
    @JsonProperty("data")
    private CategoryData data;
    
    @JsonProperty("success")
    private boolean success;
    
    @JsonProperty("traceId")
    private String traceId;

    @Data
    public static class CategoryData {
        @JsonProperty("categories")
        private List<SetuCategoryResponse> categories;
    }
} 