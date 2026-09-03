package com.gurpreet.authstarter.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Shared across every project — roles rarely need project-specific fields,
 * so unlike User, this stays a normal concrete entity, not extendable.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "roles")
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** e.g. ROLE_ADMIN, ROLE_USER, ROLE_MANAGER */
    @Column(nullable = false, unique = true, length = 50)
    private String name;

    private String description;
}
