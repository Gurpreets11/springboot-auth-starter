package com.gurpreet.authstarter.service;

import com.gurpreet.authstarter.entity.*;
import com.gurpreet.authstarter.repository.*;
import com.gurpreet.authstarter.dto.*;
import com.gurpreet.authstarter.password.PasswordResetUserProvider;
import com.gurpreet.authstarter.autoconfigure.PasswordResetProperties;
import com.gurpreet.starter.autoconfigure.JwtProperties;
import com.gurpreet.starter.security.JwtTokenProvider;
import com.gurpreet.starter.email.EmailService;
import com.gurpreet.starter.exception.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringJUnitConfig(TokenPersistenceTest.Config.class)
class TokenPersistenceTest {
    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = RefreshTokenRepository.class)
    static class Config {
        @Bean DataSource dataSource() {
            return new DriverManagerDataSource(System.getProperty("auth.test.jdbc.url", "jdbc:h2:mem:auth7b;DB_CLOSE_DELAY=-1"),
                    System.getProperty("auth.test.jdbc.user", "sa"), System.getProperty("auth.test.jdbc.password", ""));
        }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan(RefreshToken.class.getPackageName());
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }
        @Bean JpaTransactionManager transactionManager(jakarta.persistence.EntityManagerFactory emf) { return new JpaTransactionManager(emf); }
        @Bean TransactionTemplate transactions(JpaTransactionManager tm) { return new TransactionTemplate(tm); }
        @Bean JwtTokenProvider jwt() { return mock(JwtTokenProvider.class); }
        @Bean PasswordResetUserProvider users() { return mock(PasswordResetUserProvider.class); }
        @Bean PasswordEncoder encoder() { return mock(PasswordEncoder.class); }
        @Bean AuthUserLockService userLocks(DataSource ds) { return new AuthUserLockService(ds); }
        @Bean AuthService auth(RefreshTokenRepository repo, JwtTokenProvider jwt, AuthUserLockService locks) {
            return new AuthService(mock(AuthenticationManager.class), jwt, new JwtProperties(), repo,
                    name -> User.withUsername(name).password("unused").roles("USER").build(), locks);
        }
        @Bean PasswordResetService reset(PasswordResetTokenRepository repo, RefreshTokenRepository refresh, PasswordResetUserProvider users, PasswordEncoder encoder, AuthUserLockService locks) {
            return new PasswordResetService(users, repo, new PasswordResetProperties(), encoder, mock(EmailService.class), refresh, locks);
        }
    }
    @Autowired RefreshTokenRepository refresh;
    @Autowired PasswordResetTokenRepository resets;
    @Autowired TransactionTemplate tx;
    @Autowired AuthService auth;
    @Autowired PasswordResetService resetService;
    @Autowired PasswordResetUserProvider users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtTokenProvider jwt;

    @BeforeEach void clear() { refresh.deleteAll(); resets.deleteAll(); reset(users, encoder, jwt); }
    String seedRefresh() {
        String raw = OpaqueTokens.generate();
        var token = new RefreshToken(); token.setToken(OpaqueTokens.hash(raw)); token.setUsername("alice");
        token.setExpiryDate(LocalDateTime.now().plusHours(1)); refresh.saveAndFlush(token); return raw;
    }
    boolean revoked(String raw) { return tx.execute(s -> refresh.findByToken(OpaqueTokens.hash(raw)).orElseThrow().isRevoked()); }
    RefreshTokenRequest request(String raw) { var r = new RefreshTokenRequest(); r.setRefreshToken(raw); return r; }
    ResetPasswordRequest seedReset(boolean expired) {
        String raw = OpaqueTokens.generate(); var token = new PasswordResetToken();
        token.setToken(OpaqueTokens.hash(raw)); token.setUsername("alice");
        token.setExpiryDate(LocalDateTime.now().plusMinutes(expired ? -5 : 5)); resets.saveAndFlush(token);
        var r = new ResetPasswordRequest(); r.setToken(raw); r.setNewPassword("StrongPassword123!"); return r;
    }
    private void race(Runnable first, Runnable second) throws Exception {
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var start = new java.util.concurrent.CyclicBarrier(2);
        try {
            var a = pool.submit(() -> { start.await(); first.run(); return null; });
            var b = pool.submit(() -> { start.await(); second.run(); return null; });
            a.get(20, java.util.concurrent.TimeUnit.SECONDS);
            b.get(20, java.util.concurrent.TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
    }
    @Test void concurrentRefreshRevokesReplacement() throws Exception {
        String raw = seedRefresh();
        var successes = new java.util.concurrent.atomic.AtomicInteger();
        Runnable attempt = () -> {
            try { auth.refresh(request(raw)); successes.incrementAndGet(); }
            catch (UnauthorizedException expected) { }
        };
        race(attempt, attempt);
        assertEquals(1, successes.get());
        assertTrue(refresh.findAll().stream().allMatch(RefreshToken::isRevoked));
    }
    @Test void concurrentResetAndRefreshLeaveNoActiveRefresh() throws Exception {
        String raw = seedRefresh(); var r = seedReset(false);
        when(encoder.encode(r.getNewPassword())).thenReturn("encoded");
        race(() -> { try { auth.refresh(request(raw)); } catch (UnauthorizedException expected) {} },
                () -> resetService.resetPassword(r));
        assertTrue(refresh.findAll().stream().allMatch(RefreshToken::isRevoked));
        verify(users).updatePassword("alice", "encoded");
    }
    @Test void rotationAndReplayCommitRevocation() {
        String original = seedRefresh();
        String replacement = auth.refresh(request(original)).getRefreshToken();
        assertNotEquals(original, replacement); assertTrue(revoked(original)); assertFalse(revoked(replacement));
        assertThrows(UnauthorizedException.class, () -> auth.refresh(request(original)));
        assertTrue(revoked(replacement));
    }
    @Test void logoutIsIdempotent() {
        String raw = seedRefresh(); auth.logout(request(raw)); auth.logout(request(raw)); assertTrue(revoked(raw));
    }
    @Test void resetIsSingleUseAndRevokesRefresh() {
        String raw = seedRefresh(); var r = seedReset(false);
        when(encoder.encode(r.getNewPassword())).thenReturn("encoded");
        resetService.resetPassword(r); assertTrue(revoked(raw));
        assertThrows(BadRequestException.class, () -> resetService.resetPassword(r));
        verify(users, times(1)).updatePassword("alice", "encoded");
    }
    @Test void expiredResetDoesNotUpdatePassword() {
        var r = seedReset(true); assertThrows(BadRequestException.class, () -> resetService.resetPassword(r)); verifyNoInteractions(users, encoder);
    }
    @Test void failedPasswordUpdateRollsBackTokenConsumption() {
        var r = seedReset(false); when(encoder.encode(r.getNewPassword())).thenReturn("encoded");
        doThrow(new IllegalStateException("test failure")).when(users).updatePassword("alice", "encoded");
        assertThrows(IllegalStateException.class, () -> resetService.resetPassword(r));
        assertTrue(tx.execute(s -> resets.findByTokenAndUsedFalse(OpaqueTokens.hash(r.getToken())).isPresent()).booleanValue());
    }
}
