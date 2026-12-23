package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.repository.RefreshTokenRepository;
import com.gurpreet.authstarter.repository.PasswordResetTokenRepository;
import java.time.LocalDateTime;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

public class TokenCleanupService {
    private final RefreshTokenRepository refresh;
    private final PasswordResetTokenRepository reset;
    private final int retentionDays;
    public TokenCleanupService(RefreshTokenRepository refresh, PasswordResetTokenRepository reset, int retentionDays) {
        if (retentionDays < 0) throw new IllegalArgumentException("retention-days must be nonnegative");
        this.refresh = refresh;
        this.reset = reset;
        this.retentionDays = retentionDays;
    }
    @Scheduled(cron = "${gurpreet.authstarter.cleanup.cron:0 0 2 * * *}")
    @Transactional
    public void cleanup() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        refresh.deleteExpiredBefore(cutoff);
        reset.deleteExpiredBefore(cutoff);
    }
}
