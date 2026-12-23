package com.gurpreet.authstarter.dto;

import com.gurpreet.starter.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class LoginRequest extends BaseRequest {

    @NotBlank(message = "username is required")
    @jakarta.validation.constraints.Size(max = 100)
    private String username;

    @NotBlank(message = "password is required")
    @lombok.ToString.Exclude
    @jakarta.validation.constraints.Size(max = 1024)
    private String password;
}
