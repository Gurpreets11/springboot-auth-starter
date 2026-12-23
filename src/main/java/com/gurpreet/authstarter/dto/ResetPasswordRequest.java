package com.gurpreet.authstarter.dto;

import com.gurpreet.starter.request.BaseRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ResetPasswordRequest extends BaseRequest {

    @NotBlank(message = "token is required")
    @Size(max = 512)
    @lombok.ToString.Exclude
    private String token;

    @NotBlank(message = "newPassword is required")
    @Size(min = 12, max = 64)
    @lombok.ToString.Exclude
    private String newPassword;
}
