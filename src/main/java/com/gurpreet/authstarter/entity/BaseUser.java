package com.gurpreet.authstarter.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Shared user base — extend this in each project's own entity to add
 * project-specific fields, instead of forking the whole users table.
 *
 * Example:
 *   @Entity
 *   @Table(name = "users")
 *   public class CrmUser extends BaseUser {
 *       private String department;
 *       private String employeeCode;
 *   }
 *
 * The base "users" table (this class's columns) is created by this
 * starter's Flyway migration (V2__create_users_table.sql). If your
 * project adds extra columns, add your OWN migration script (e.g.
 * V6__add_crm_user_fields.sql) with ALTER TABLE statements — don't
 * edit this starter's migrations.
 */
@Data
@MappedSuperclass
public abstract class BaseUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false)
    private boolean accountNonLocked = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles = new HashSet<>();

    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
