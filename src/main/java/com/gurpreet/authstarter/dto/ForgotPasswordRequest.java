package com.gurpreet.authstarter.dto;

import com.gurpreet.starter.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ForgotPasswordRequest extends BaseRequest {

    @NotBlank(message = "identifier (username or email) is required")
    private String identifier;
}
