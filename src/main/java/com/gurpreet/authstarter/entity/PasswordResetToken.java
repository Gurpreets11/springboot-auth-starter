package com.gurpreet.authstarter.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Stores password reset tokens by username (String), same pattern as
 * RefreshToken - deliberately NOT linked via a JPA relation to a
 * concrete User entity, keeping this starter decoupled from whatever
 * User subclass each project defines.
 */
@lombok.Getter
@lombok.Setter
@lombok.ToString
@Entity
@Table(name = "password_reset_tokens", indexes = {
    @Index(name = "idx_password_reset_tokens_username", columnList = "username"),
    @Index(name = "idx_password_reset_tokens_expiry", columnList = "expiry_date")
})
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    @lombok.ToString.Exclude
    private String token;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(name = "expiry_date", nullable = false)
    private LocalDateTime expiryDate;

    @Column(nullable = false)
    private boolean used = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
