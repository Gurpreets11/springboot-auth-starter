package com.gurpreet.authstarter.repository;

import com.gurpreet.authstarter.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @org.springframework.data.jpa.repository.Query("select t.username from RefreshToken t where t.token = :token")
    Optional<String> findUsernameByToken(@org.springframework.data.repository.query.Param("token") String token);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByToken(String token);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update RefreshToken r set r.revoked = true where r.username = :username and r.revoked = false")
    int revokeAllByUsername(@org.springframework.data.repository.query.Param("username") String username);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update RefreshToken r set r.revoked = true where r.token = :token and r.revoked = false")
    int revokeByToken(@org.springframework.data.repository.query.Param("token") String token);

    void deleteAllByUsername(String username);
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("delete from RefreshToken t where t.expiryDate < :cutoff")
    int deleteExpiredBefore(@org.springframework.data.repository.query.Param("cutoff") java.time.LocalDateTime cutoff);
}
