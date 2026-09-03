package com.gurpreet.authstarter.dto;

import com.gurpreet.starter.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class RefreshTokenRequest extends BaseRequest {

    @NotBlank(message = "refreshToken is required")
    private String refreshToken;
}
