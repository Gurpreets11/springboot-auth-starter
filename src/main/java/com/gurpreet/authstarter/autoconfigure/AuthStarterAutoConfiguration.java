package com.gurpreet.authstarter.autoconfigure;

import com.gurpreet.authstarter.controller.AuthController;
import com.gurpreet.authstarter.service.AuthService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Picked up automatically via
 * META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
 * the moment springboot-auth-starter is added as a dependency.
 *
 * Registers this starter's entities/repositories (Role, RefreshToken) and
 * the AuthController/AuthService beans, IN ADDITION to whatever the
 * consuming project scans for its own User entity/repository.
 */

//@EntityScan(basePackages = "com.gurpreet.authstarter.entity")
//@EnableJpaRepositories(basePackages = "com.gurpreet.authstarter.repository")

@AutoConfiguration
@ConditionalOnWebApplication
@Import({
        AuthService.class,
        AuthController.class
})
public class AuthStarterAutoConfiguration {
}
