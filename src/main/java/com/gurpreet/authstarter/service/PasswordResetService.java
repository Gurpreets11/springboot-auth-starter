package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.autoconfigure.PasswordResetProperties;
import com.gurpreet.authstarter.dto.ForgotPasswordRequest;
import com.gurpreet.authstarter.dto.ResetPasswordRequest;
import com.gurpreet.authstarter.entity.PasswordResetToken;
import com.gurpreet.authstarter.password.PasswordResetUserProvider;
import com.gurpreet.authstarter.repository.PasswordResetTokenRepository;
import com.gurpreet.starter.email.EmailService;
import com.gurpreet.starter.exception.BadRequestException;
import com.gurpreet.authstarter.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Only activates (see AuthStarterAutoConfiguration) if the consuming
 * project has implemented PasswordResetUserProvider - opt-in, same as
 * how AuthController/AuthService always activate but this doesn't.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final PasswordResetUserProvider userProvider;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetProperties passwordResetProperties;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthUserLockService userLocks;

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void requestReset(ForgotPasswordRequest request) {
        Optional<PasswordResetUserProvider.UserContact> userOpt =
                userProvider.findByIdentifier(request.getIdentifier());

        // Deliberately do NOT reveal whether the identifier matched a real
        // account - responding the same way either way prevents user
        // enumeration (an attacker probing which emails/usernames exist).
        if (userOpt.isEmpty()) {
            return;
        }

        PasswordResetUserProvider.UserContact user = userOpt.get();

        userLocks.lock(user.username());
        // one active reset token per user - drop any previous unused one
        tokenRepository.deleteAllByUsername(user.username());

        String tokenValue = OpaqueTokens.generate();
        PasswordResetToken token = new PasswordResetToken();
        token.setToken(OpaqueTokens.hash(tokenValue));
        token.setUsername(user.username());
        token.setExpiryDate(LocalDateTime.now().plusMinutes(passwordResetProperties.getTokenExpiryMinutes()));
        tokenRepository.save(token);

        String resetUrl = passwordResetProperties.getResetUrlTemplate().replace("{token}", tokenValue);
        String body = "Hi " + user.username() + ",\n\n"
                + "We received a request to reset your password. Click the link below to choose a new one:\n\n"
                + resetUrl + "\n\n"
                + "This link expires in " + passwordResetProperties.getTokenExpiryMinutes() + " minutes. "
                + "If you didn't request this, you can safely ignore this email.";

        org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                new org.springframework.transaction.support.TransactionSynchronization() {
                    @Override public void afterCommit() {
                        try {
                            emailService.send(user.email(), passwordResetProperties.getEmailSubject(), body);
                        } catch (RuntimeException ex) {
                            log.warn("Password reset email delivery failed");
                        }
                    }
                });
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void resetPassword(ResetPasswordRequest request) {
        if (!OpaqueTokens.valid(request.getToken())) {
            throw new BadRequestException("Invalid or expired reset token");
        }
        String hash = OpaqueTokens.hash(request.getToken());
        String username = tokenRepository.findUsernameByToken(hash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));
        userLocks.lock(username);
        PasswordResetToken token = tokenRepository.findByTokenAndUsedFalse(hash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        if (!token.getExpiryDate().isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        PasswordResetSecurity.validatePassword(request.getNewPassword());
        userProvider.updatePassword(token.getUsername(), passwordEncoder.encode(request.getNewPassword()));

        token.setUsed(true);
        tokenRepository.save(token);

        refreshTokenRepository.revokeAllByUsername(token.getUsername());
    }
}
