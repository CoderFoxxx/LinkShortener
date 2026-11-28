package me.twintailedfoxxx.linkshortener.identity.repository;

import jakarta.transaction.Transactional;
import me.twintailedfoxxx.linkshortener.identity.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);
    Optional<RefreshToken> findByUsername(String refreshToken);

    @Transactional
    void deleteByUsername(String username);
}
