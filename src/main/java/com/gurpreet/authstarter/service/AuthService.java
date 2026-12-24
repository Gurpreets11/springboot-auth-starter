package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.dto.LoginRequest;
import com.gurpreet.authstarter.dto.LoginResponse;
import com.gurpreet.authstarter.dto.RefreshTokenRequest;
import com.gurpreet.authstarter.entity.RefreshToken;
import com.gurpreet.authstarter.repository.RefreshTokenRepository;
import com.gurpreet.starter.autoconfigure.JwtProperties;
import com.gurpreet.starter.exception.UnauthorizedException;
import com.gurpreet.starter.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import org.springframework.security.authentication.BadCredentialsException;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Fully ready-to-use login / refresh / logout flow.
 *
 * Deliberately does NOT touch a concrete User entity — authentication
 * itself is delegated to AuthenticationManager, which in turn uses
 * whatever UserDetailsService the consuming project has implemented
 * against its own User subclass. This keeps the auth-starter reusable
 * across projects with completely different User schemas.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserDetailsService userDetailsService;
    private final AuthUserLockService userLocks;

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Invalid username or password");
        }

        String username = authentication.getName();
        userLocks.lock(username);
        // Recheck credentials after acquiring the lock, in case a reset committed.
        authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        if (authentication == null || !authentication.isAuthenticated() || !username.equals(authentication.getName())) {
            throw new BadCredentialsException("Invalid username or password");
        }
        String accessToken = jwtTokenProvider.generateAccessToken(authentication);
        String refreshTokenValue = OpaqueTokens.generate();

        // one active refresh token per user - drop old ones on fresh login
        refreshTokenRepository.revokeAllByUsername(authentication.getName());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(OpaqueTokens.hash(refreshTokenValue));
        refreshToken.setUsername(authentication.getName());
        refreshToken.setExpiryDate(LocalDateTime.now().plus(java.time.Duration.ofMillis(jwtProperties.getRefreshExpirationMs())));
        refreshTokenRepository.save(refreshToken);

        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .tokenType(jwtProperties.getPrefix().trim())
                .username(authentication.getName())
                .roles(roles)
                .expiresInMs(jwtProperties.getExpirationMs())
                .build();
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED, noRollbackFor = UnauthorizedException.class)
    public LoginResponse refresh(RefreshTokenRequest request) {
        if (!OpaqueTokens.valid(request.getRefreshToken())) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        String hash = OpaqueTokens.hash(request.getRefreshToken());
        String username = refreshTokenRepository.findUsernameByToken(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        userLocks.lock(username);
        RefreshToken stored = refreshTokenRepository.findByToken(hash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
        if (!stored.getExpiryDate().isAfter(LocalDateTime.now())) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllByUsername(stored.getUsername());
            throw new UnauthorizedException("Invalid refresh token");
        }

        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(stored.getUsername());
        } catch (UsernameNotFoundException ex) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        if (!user.isEnabled() || !user.isAccountNonLocked() || !user.isAccountNonExpired()
                || !user.isCredentialsNonExpired() || !stored.getUsername().equals(user.getUsername())) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        List<String> roles = user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        String newAccessToken = jwtTokenProvider.generateAccessToken(stored.getUsername(), roles);

        stored.setRevoked(true);
        String replacement = OpaqueTokens.generate();
        RefreshToken next = new RefreshToken();
        next.setToken(OpaqueTokens.hash(replacement));
        next.setUsername(stored.getUsername());
        next.setExpiryDate(stored.getExpiryDate());
        refreshTokenRepository.save(next);

        return LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(replacement)
                .tokenType(jwtProperties.getPrefix().trim())
                .username(stored.getUsername())
                .roles(roles)
                .expiresInMs(jwtProperties.getExpirationMs())
                .build();
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void logout(RefreshTokenRequest request) {
        if (OpaqueTokens.valid(request.getRefreshToken())) {
            refreshTokenRepository.findUsernameByToken(OpaqueTokens.hash(request.getRefreshToken())).ifPresent(username -> {
                userLocks.lock(username);
                refreshTokenRepository.revokeAllByUsername(username);
            });
        }
    }
}
