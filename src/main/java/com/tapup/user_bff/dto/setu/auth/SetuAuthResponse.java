package com.tapup.user_bff.dto.setu.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SetuAuthResponse {
    @JsonProperty("success")
    private boolean success;

    @JsonProperty("token")
    private String token;

    @JsonProperty("expiresIn")
    private int expiresIn;
} 