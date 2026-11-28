package me.twintailedfoxxx.linkshortener.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "users")
@RequiredArgsConstructor
@Getter
@Setter
public class User implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "user_id")
    private final UUID userId;

    @Column(nullable = false, unique = true, length = 32)
    private final String username;

    @Column(name = "hashed_password", nullable = false)
    private final String hashedPassword;

    @Column(name = "created_at", nullable = false)
    public final Instant createdAt;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    public User(UUID userId, String username, String hashedPassword,  Instant createdAt, Instant lastLoginAt) {
        this.userId = userId;
        this.username = username;
        this.hashedPassword = hashedPassword;
        this.createdAt = createdAt;
        this.lastLoginAt = lastLoginAt;
    }

    public User(String username, String hashedPassword) {
        this(null, username, hashedPassword, Instant.now(), Instant.now());
    }

    public User() {
        this(null, null, null, null);
    }

    @Override
    public @NullMarked Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public @NullMarked String getUsername() {
        return username;
    }

    @Override
    public @Nullable String getPassword() {
        return hashedPassword;
    }
}
