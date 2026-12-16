package com.gurpreet.authstarter.controller;

import com.gurpreet.authstarter.dto.ForgotPasswordRequest;
import com.gurpreet.authstarter.dto.ResetPasswordRequest;
import com.gurpreet.authstarter.service.PasswordResetService;
import com.gurpreet.starter.response.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Only registered (see AuthStarterAutoConfiguration) if the consuming
 * project has implemented PasswordResetUserProvider. Already covered by
 * the default /api/auth/** public-endpoints entry - no extra security
 * config needed to expose these.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    @PostMapping("/forgot-password")
    public ResponseEntity<BaseResponse<Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.requestReset(request);
        // Same message whether or not the identifier matched a real account - prevents user enumeration.
        return ResponseEntity.ok(BaseResponse.success(null,
                "If an account matches that username/email, a reset link has been sent", 200));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<BaseResponse<Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request);
        return ResponseEntity.ok(BaseResponse.success(null, "Password reset successfully", 200));
    }
}
