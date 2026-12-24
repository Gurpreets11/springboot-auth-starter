package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.autoconfigure.PasswordResetProperties;
import com.gurpreet.starter.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordResetSecurityTest {
    @Test void enforcesUtf8Limit() {
        assertDoesNotThrow(() -> PasswordResetSecurity.validatePassword("é".repeat(36)));
        assertThrows(BadRequestException.class, () -> PasswordResetSecurity.validatePassword("é".repeat(37)));
        assertThrows(BadRequestException.class, () -> PasswordResetSecurity.validatePassword("short"));
    }
    @Test void validatesResetUrl() {
        var p = new PasswordResetProperties();
        assertDoesNotThrow(() -> PasswordResetSecurity.validateConfiguration(p));
        p.setResetUrlTemplate("https://example.com/reset?token={token}");
        assertDoesNotThrow(() -> PasswordResetSecurity.validateConfiguration(p));
        for (String invalid : new String[]{"http://example.com/{token}", "https://example.com/reset", "https://{token}.example.com/reset", "https://user@example.com/{token}"}) {
            p.setResetUrlTemplate(invalid);
            assertThrows(IllegalArgumentException.class, () -> PasswordResetSecurity.validateConfiguration(p));
        }
    }
}
