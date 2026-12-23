package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.dto.RefreshTokenRequest;
import com.gurpreet.authstarter.entity.RefreshToken;
import com.gurpreet.authstarter.repository.RefreshTokenRepository;
import com.gurpreet.starter.autoconfigure.JwtProperties;
import com.gurpreet.starter.exception.UnauthorizedException;
import com.gurpreet.starter.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    @Test
    void refreshReloadsAuthoritiesAndRejectsDisabledUserAndAccessToken() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("test-only-secret-at-least-32-bytes-long");
        JwtTokenProvider jwt = new JwtTokenProvider(properties);
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        UserDetailsService users = mock(UserDetailsService.class);
        AuthService service = new AuthService(mock(AuthenticationManager.class), jwt, properties, repository, users);
        RefreshToken stored = new RefreshToken();
        stored.setUsername("alice");
        stored.setToken(jwt.generateRefreshToken("alice"));
        stored.setExpiryDate(LocalDateTime.now().plusHours(1));
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(stored.getToken());
        when(repository.findByTokenAndRevokedFalse(request.getRefreshToken())).thenReturn(Optional.of(stored));
        when(users.loadUserByUsername("alice")).thenReturn(User.withUsername("alice").password("unused").roles("USER").build());
        assertEquals(java.util.List.of("ROLE_USER"), jwt.parseAccessToken(service.refresh(request).getAccessToken()).roles());
        when(users.loadUserByUsername("alice")).thenReturn(User.withUsername("alice").password("unused").roles("USER").disabled(true).build());
        assertThrows(UnauthorizedException.class, () -> service.refresh(request));
        stored.setToken(jwt.generateAccessToken("alice", java.util.List.of("ROLE_USER")));
        assertThrows(UnauthorizedException.class, () -> service.refresh(request));
    }
}
