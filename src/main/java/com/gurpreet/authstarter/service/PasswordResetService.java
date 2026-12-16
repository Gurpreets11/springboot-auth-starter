package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.autoconfigure.PasswordResetProperties;
import com.gurpreet.authstarter.dto.ForgotPasswordRequest;
import com.gurpreet.authstarter.dto.ResetPasswordRequest;
import com.gurpreet.authstarter.entity.PasswordResetToken;
import com.gurpreet.authstarter.password.PasswordResetUserProvider;
import com.gurpreet.authstarter.repository.PasswordResetTokenRepository;
import com.gurpreet.starter.email.EmailService;
import com.gurpreet.starter.exception.BadRequestException;
import com.gurpreet.starter.util.StringUtils;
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

    @Transactional
    public void requestReset(ForgotPasswordRequest request) {
        Optional<PasswordResetUserProvider.UserContact> userOpt =
                userProvider.findByIdentifier(request.getIdentifier());

        // Deliberately do NOT reveal whether the identifier matched a real
        // account - responding the same way either way prevents user
        // enumeration (an attacker probing which emails/usernames exist).
        if (userOpt.isEmpty()) {
            log.debug("Password reset requested for unknown identifier [{}] - no email sent", request.getIdentifier());
            return;
        }

        PasswordResetUserProvider.UserContact user = userOpt.get();

        // one active reset token per user - drop any previous unused one
        tokenRepository.deleteAllByUsername(user.username());

        String tokenValue = StringUtils.generateUuid();
        PasswordResetToken token = new PasswordResetToken();
        token.setToken(tokenValue);
        token.setUsername(user.username());
        token.setExpiryDate(LocalDateTime.now().plusMinutes(passwordResetProperties.getTokenExpiryMinutes()));
        tokenRepository.save(token);

        String resetUrl = passwordResetProperties.getResetUrlTemplate().replace("{token}", tokenValue);
        String body = "Hi " + user.username() + ",\n\n"
                + "We received a request to reset your password. Click the link below to choose a new one:\n\n"
                + resetUrl + "\n\n"
                + "This link expires in " + passwordResetProperties.getTokenExpiryMinutes() + " minutes. "
                + "If you didn't request this, you can safely ignore this email.";

        emailService.send(user.email(), passwordResetProperties.getEmailSubject(), body);
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = tokenRepository.findByTokenAndUsedFalse(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid or already-used reset token"));

        if (token.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Reset token has expired - please request a new one");
        }

        userProvider.updatePassword(token.getUsername(), passwordEncoder.encode(request.getNewPassword()));

        token.setUsed(true);
        tokenRepository.save(token);

        log.info("Password reset successfully for user [{}]", token.getUsername());
    }
}
