package com.gurpreet.authstarter.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    @lombok.ToString.Exclude
    private String accessToken;
    @lombok.ToString.Exclude
    private String refreshToken;
    private String tokenType; // "Bearer"
    private String username;
    private List<String> roles;
    private long expiresInMs;
}
