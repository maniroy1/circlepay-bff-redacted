package com.tapup.user_bff.dto.notification;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PushNotificationDto {
    private String title;
    private String body;
    private String token;
    private String screen;
    private Map<String, String> params;
}
