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
import io.jsonwebtoken.JwtException;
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

    @Transactional
    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        String accessToken = jwtTokenProvider.generateAccessToken(authentication);
        String refreshTokenValue = jwtTokenProvider.generateRefreshToken(authentication.getName());

        // one active refresh token per user - drop old ones on fresh login
        refreshTokenRepository.deleteAllByUsername(authentication.getName());

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(refreshTokenValue);
        refreshToken.setUsername(authentication.getName());
        refreshToken.setExpiryDate(LocalDateTime.now().plusSeconds(jwtProperties.getRefreshExpirationMs() / 1000));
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

    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepository.findByTokenAndRevokedFalse(request.getRefreshToken())
                .orElseThrow(() -> new UnauthorizedException("Invalid or revoked refresh token"));

        if (stored.getExpiryDate().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(stored);
            throw new UnauthorizedException("Refresh token expired, please login again");
        }

        try {
            if (!stored.getUsername().equals(jwtTokenProvider.parseRefreshToken(stored.getToken()))) {
                throw new UnauthorizedException("Invalid refresh token");
            }
        } catch (JwtException | IllegalArgumentException ex) {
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

        return LoginResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(stored.getToken()) // refresh token itself stays valid until its own expiry
                .tokenType(jwtProperties.getPrefix().trim())
                .username(stored.getUsername())
                .roles(roles)
                .expiresInMs(jwtProperties.getExpirationMs())
                .build();
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenRepository.findByTokenAndRevokedFalse(request.getRefreshToken())
                .ifPresent(rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                });
    }
}
