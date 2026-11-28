package me.twintailedfoxxx.linkshortener.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
@Getter
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(nullable = false, length = 32)
    private final String username;

    @Column(unique = true, nullable = false)
    private final String token;

    @Column(nullable = false)
    private final Instant expiresIn;

    public RefreshToken(String username, String token, Instant expiresIn) {
        this.username = username;
        this.token = token;
        this.expiresIn = expiresIn;
    }

    public RefreshToken() {
        this.username = null;
        this.token = null;
        this.expiresIn = null;
    }
}
