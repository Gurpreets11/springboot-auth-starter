package com.gurpreet.authstarter.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import javax.sql.DataSource;
import java.sql.SQLException;

/** A durable per-user mutex, shared by all application instances. */
public class AuthUserLockService {
    private final JdbcTemplate jdbc;
    private final String upsert;

    public AuthUserLockService(DataSource source) {
        jdbc = new JdbcTemplate(source);
        try (var connection = source.getConnection()) {
            upsert = switch (connection.getMetaData().getDatabaseProductName()) {
                case "PostgreSQL" -> "INSERT INTO auth_user_locks(username) VALUES (?) ON CONFLICT (username) DO NOTHING";
                case "MySQL" -> "INSERT INTO auth_user_locks(username) VALUES (?) ON DUPLICATE KEY UPDATE username = username";
                case "H2" -> "MERGE INTO auth_user_locks(username) KEY(username) VALUES (?)";
                default -> throw new IllegalStateException("Unsupported auth lock database");
            };
        } catch (SQLException ex) {
            throw new IllegalStateException("Cannot initialize auth user locking", ex);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(String username) {
        jdbc.update(upsert, username);
        jdbc.queryForObject("SELECT username FROM auth_user_locks WHERE username = ? FOR UPDATE", String.class, username);
    }
}
