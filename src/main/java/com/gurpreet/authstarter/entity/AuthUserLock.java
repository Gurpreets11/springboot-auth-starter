package com.gurpreet.authstarter.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "auth_user_locks")
public class AuthUserLock {
    @Id
    @Column(length = 100, nullable = false)
    private String username;
    protected AuthUserLock() {}
}
