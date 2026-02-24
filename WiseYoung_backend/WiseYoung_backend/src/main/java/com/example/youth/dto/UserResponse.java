package com.example.youth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private String userId;
    private String email;
    private Boolean emailVerified;
    private String loginType;
    private String osType;
    private String appVersion;
    private String pushToken;
    private String deviceId;
    private String createdAt;
}
