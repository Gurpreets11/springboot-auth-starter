package com.gurpreet.authstarter.controller;

import com.gurpreet.authstarter.dto.LoginRequest;
import com.gurpreet.authstarter.dto.LoginResponse;
import com.gurpreet.authstarter.dto.RefreshTokenRequest;
import com.gurpreet.authstarter.service.AuthService;
import com.gurpreet.starter.response.BaseResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Ready-to-use out of the box: /api/auth/login, /api/auth/refresh, /api/auth/logout.
 *
 * NOTE: There is deliberately no /api/auth/register here — registration
 * fields differ per project (CRM vs e-commerce vs internal tool). Add a
 * RegisterController in your own project; it just needs to encode the
 * password with the PasswordEncoder bean (from springboot-api-starter)
 * and assign roles via RoleRepository (from this starter) before saving
 * your own User entity.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<BaseResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(BaseResponse.success(response, "Login successful", 200));
    }

    @PostMapping("/refresh")
    public ResponseEntity<BaseResponse<LoginResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        LoginResponse response = authService.refresh(request);
        return ResponseEntity.ok(BaseResponse.success(response, "Token refreshed", 200));
    }

    @PostMapping("/logout")
    public ResponseEntity<BaseResponse<Object>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(BaseResponse.success(null, "Logged out successfully", 200));
    }
}
