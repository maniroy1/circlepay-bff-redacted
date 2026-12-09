package com.tapup.user_bff.dto.setu.auth;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class SetuAuthRequest {
    @JsonProperty("clientID")
    private String clientId;

    @JsonProperty("secret")
    private String secret;
} 