package com.gurpreet.authstarter.service;
import com.gurpreet.authstarter.repository.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class TokenCleanupServiceTest {
    @Test void retainsRecentExpiredTokens() {
        var refresh = mock(RefreshTokenRepository.class);
        var reset = mock(PasswordResetTokenRepository.class);
        var before = LocalDateTime.now().minusDays(7);
        new TokenCleanupService(refresh, reset, 7).cleanup();
        var cutoff = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(refresh).deleteExpiredBefore(cutoff.capture());
        verify(reset).deleteExpiredBefore(cutoff.getValue());
        assertFalse(cutoff.getValue().isBefore(before));
        assertFalse(cutoff.getValue().isAfter(LocalDateTime.now().minusDays(7)));
        assertThrows(IllegalArgumentException.class, () -> new TokenCleanupService(refresh, reset, -1));
    }
}
