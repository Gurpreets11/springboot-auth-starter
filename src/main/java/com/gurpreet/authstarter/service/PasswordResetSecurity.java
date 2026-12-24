package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.autoconfigure.PasswordResetProperties;
import com.gurpreet.starter.exception.BadRequestException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public final class PasswordResetSecurity {
    private PasswordResetSecurity() {}

    static void validatePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 12
                || password.length() > 64 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password must contain 12 to 64 characters and at most 72 UTF-8 bytes");
        }
    }

    public static void validateConfiguration(PasswordResetProperties properties) {
        String template = properties.getResetUrlTemplate();
        if (properties.getTokenExpiryMinutes() <= 0 || template == null
                || !template.contains("{token}")
                || template.indexOf("{token}") != template.lastIndexOf("{token}")) {
            throw new IllegalArgumentException("Invalid password reset configuration");
        }
        URI uri;
        try {
            uri = URI.create(template.replace("{token}", "RESET_TOKEN_PLACEHOLDER"));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid password reset URL template");
        }
        String host = uri.getHost();
        boolean local = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        if (host == null || uri.getUserInfo() != null || uri.getRawAuthority().contains("RESET_TOKEN_PLACEHOLDER")
                || !("https".equalsIgnoreCase(uri.getScheme()) || (local && "http".equalsIgnoreCase(uri.getScheme())))) {
            throw new IllegalArgumentException("Password reset URL must use HTTPS (HTTP allowed only for local development)");
        }
    }
}
