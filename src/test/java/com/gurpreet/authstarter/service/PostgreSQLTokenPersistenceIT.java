package com.gurpreet.authstarter.service;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.context.annotation.*;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import javax.sql.DataSource;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.core.io.FileSystemResource;

@SpringJUnitConfig(PostgreSQLTokenPersistenceIT.DatabaseConfig.class)
class PostgreSQLTokenPersistenceIT extends TokenPersistenceTest {
    @Configuration(proxyBeanMethods = false)
    static class DatabaseConfig extends Config {
        @Bean @Override DataSource dataSource() {
            var db = databaseHolder;
            db.start();
            return new DriverManagerDataSource(db.getJdbcUrl(), db.getUsername(), db.getPassword());
        }
        private final PostgreSQLContainer databaseHolder = new PostgreSQLContainer("postgres:16");
        @Bean @Override LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var jdbc = new JdbcTemplate(ds);
            for (String table : new String[]{"refresh_tokens", "password_reset_tokens"}) {
                String flag = table.equals("refresh_tokens") ? "revoked" : "used";
                jdbc.execute("CREATE TABLE " + table + " (id BIGSERIAL PRIMARY KEY, token VARCHAR(512) NOT NULL UNIQUE, username VARCHAR(100) NOT NULL, expiry_date TIMESTAMP NOT NULL, " + flag + " BOOLEAN NOT NULL, created_at TIMESTAMP NOT NULL)");
                jdbc.execute("CREATE INDEX idx_" + table + "_username ON " + table + " (username)");
            }
            // Role is also scanned by the starter persistence configuration.
            jdbc.execute("CREATE TABLE roles (id BIGSERIAL PRIMARY KEY, name VARCHAR(50) NOT NULL UNIQUE, description VARCHAR(255))");
            try (var connection = ds.getConnection()) {
                ScriptUtils.executeSqlScript(connection, new FileSystemResource("docs/migrations/token-storage-postgresql.sql"));
                ScriptUtils.executeSqlScript(connection, new FileSystemResource("docs/migrations/user-lock-postgresql.sql"));
            } catch (java.sql.SQLException ex) { throw new IllegalStateException(ex); }
            var factory = super.entityManagerFactory(ds);
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "validate"));
            return factory;
        }
        @jakarta.annotation.PreDestroy void stop() { databaseHolder.stop(); }
    }
}
