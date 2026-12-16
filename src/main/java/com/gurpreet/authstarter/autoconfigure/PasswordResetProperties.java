package com.gurpreet.authstarter.autoconfigure;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * gurpreet:
 *   authstarter:
 *     password-reset:
 *       token-expiry-minutes: 30
 *       reset-url-template: "https://app.yourdomain.com/reset-password?token={token}"
 *       email-subject: "Reset your password"
 */
@Data
@ConfigurationProperties(prefix = "gurpreet.authstarter.password-reset")
public class PasswordResetProperties {

    private int tokenExpiryMinutes = 30;
    private String resetUrlTemplate = "http://localhost:4200/reset-password?token={token}";
    private String emailSubject = "Reset your password";
}
