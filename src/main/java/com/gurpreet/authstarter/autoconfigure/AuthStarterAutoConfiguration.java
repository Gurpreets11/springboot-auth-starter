package com.gurpreet.authstarter.autoconfigure;

import com.gurpreet.authstarter.controller.AuthController;
import com.gurpreet.authstarter.controller.PasswordResetController;
import com.gurpreet.authstarter.password.PasswordResetUserProvider;
import com.gurpreet.authstarter.service.AuthService;
import com.gurpreet.authstarter.service.PasswordResetService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Picked up automatically via
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
 * the moment springboot-auth-starter is added as a dependency.
 *
 * Registers AuthController/AuthService always. PasswordResetController/
 * PasswordResetService only activate if the consuming project has
 * implemented PasswordResetUserProvider - opt-in, since not every
 * project needs password reset immediately.
 *
 * Deliberately does NOT declare @EntityScan/@EnableJpaRepositories here
 * (doing so in a starter disables Spring Boot's default scanning for the
 * WHOLE consuming app). The consuming project's main
 * @SpringBootApplication class must declare both, covering its own
 * packages AND com.gurpreet.authstarter - see this starter's README.
 */
@AutoConfiguration(after = com.gurpreet.starter.autoconfigure.StarterAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(PasswordResetProperties.class)
@Import({
        AuthService.class,
        AuthController.class
})
public class AuthStarterAutoConfiguration {

    @Bean
    public com.gurpreet.authstarter.service.AuthUserLockService authUserLockService(javax.sql.DataSource dataSource) {
        return new com.gurpreet.authstarter.service.AuthUserLockService(dataSource);
    }

    @Bean
    @ConditionalOnBean(PasswordResetUserProvider.class)
    public PasswordResetService passwordResetService(
            PasswordResetUserProvider userProvider,
            com.gurpreet.authstarter.repository.PasswordResetTokenRepository tokenRepository,
            PasswordResetProperties passwordResetProperties,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder,
            com.gurpreet.starter.email.EmailService emailService,
            com.gurpreet.authstarter.repository.RefreshTokenRepository refreshTokenRepository,
            com.gurpreet.authstarter.service.AuthUserLockService userLocks) {
        com.gurpreet.authstarter.service.PasswordResetSecurity.validateConfiguration(passwordResetProperties);
        return new PasswordResetService(userProvider, tokenRepository, passwordResetProperties, passwordEncoder, emailService, refreshTokenRepository, userLocks);
    }

    @Bean
    @ConditionalOnBean(PasswordResetService.class)
    public PasswordResetController passwordResetController(PasswordResetService passwordResetService) {
        return new PasswordResetController(passwordResetService);
    }
    @org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix = "gurpreet.authstarter.cleanup", name = "enabled", havingValue = "true")
    @org.springframework.scheduling.annotation.EnableScheduling
    static class CleanupConfiguration {
        @Bean
        com.gurpreet.authstarter.service.TokenCleanupService tokenCleanupService(
                com.gurpreet.authstarter.repository.RefreshTokenRepository refresh,
                com.gurpreet.authstarter.repository.PasswordResetTokenRepository reset,
                @org.springframework.beans.factory.annotation.Value("${gurpreet.authstarter.cleanup.retention-days:7}") int retentionDays) {
            return new com.gurpreet.authstarter.service.TokenCleanupService(refresh, reset, retentionDays);
        }
    }
}
