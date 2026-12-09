package com.tapup.user_bff.dto.setu.biller;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import java.util.List;

@Data
public class SetuBillerListResponse {

    @JsonProperty("data")
    private BillerData data;

    @JsonProperty("success")
    private boolean success;

    @JsonProperty("traceId")
    private String traceId;

    @Data
    public static class BillerData {
        @JsonProperty("billers")
        private List<SetuBillerResponse> billers;

        @JsonProperty("total")
        private int total;

        @JsonProperty("nextPage")
        private String nextPage;

    }
} 