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
        AuthService service = new AuthService(mock(AuthenticationManager.class), jwt, properties, repository, users, mock(AuthUserLockService.class));
        RefreshToken stored = new RefreshToken();
        stored.setUsername("alice");
        String raw = OpaqueTokens.generate();
        stored.setToken(OpaqueTokens.hash(raw));
        stored.setExpiryDate(LocalDateTime.now().plusHours(1));
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken(raw);
        when(repository.findUsernameByToken(OpaqueTokens.hash(raw))).thenReturn(Optional.of("alice"));
        when(repository.findByToken(OpaqueTokens.hash(raw))).thenReturn(Optional.of(stored));
        when(users.loadUserByUsername("alice")).thenReturn(User.withUsername("alice").password("unused").roles("USER").build());
        assertEquals(java.util.List.of("ROLE_USER"), jwt.parseAccessToken(service.refresh(request).getAccessToken()).roles());
        assertTrue(stored.isRevoked());
        assertThrows(UnauthorizedException.class, () -> service.refresh(request));
        verify(repository).revokeAllByUsername("alice");
        stored.setRevoked(false);
        when(users.loadUserByUsername("alice")).thenReturn(User.withUsername("alice").password("unused").roles("USER").disabled(true).build());
        assertThrows(UnauthorizedException.class, () -> service.refresh(request));
        request.setRefreshToken(jwt.generateAccessToken("alice", java.util.List.of("ROLE_USER")));
        assertThrows(UnauthorizedException.class, () -> service.refresh(request));
    }

    @Test
    void logoutIsIdempotent() {
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        AuthService service = new AuthService(mock(AuthenticationManager.class), mock(JwtTokenProvider.class),
                new JwtProperties(), repository, mock(UserDetailsService.class), mock(AuthUserLockService.class));
        RefreshTokenRequest request = new RefreshTokenRequest();
        String raw = OpaqueTokens.generate();
        request.setRefreshToken(raw);
        when(repository.findUsernameByToken(OpaqueTokens.hash(raw))).thenReturn(Optional.of("alice"));
        service.logout(request);
        service.logout(request);
        verify(repository, times(2)).revokeAllByUsername("alice");
    }

    @Test
    void unauthenticatedResultCannotIssueTokens() {
        AuthenticationManager manager = mock(AuthenticationManager.class);
        JwtTokenProvider jwt = mock(JwtTokenProvider.class);
        RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
        AuthService service = new AuthService(manager, jwt, new JwtProperties(), repository, mock(UserDetailsService.class), mock(AuthUserLockService.class));
        var request = new com.gurpreet.authstarter.dto.LoginRequest();
        request.setUsername("alice");
        request.setPassword("password");
        when(manager.authenticate(any())).thenReturn(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("alice", "password"));
        assertThrows(org.springframework.security.authentication.BadCredentialsException.class, () -> service.login(request));
        verifyNoInteractions(jwt, repository);
    }
}
