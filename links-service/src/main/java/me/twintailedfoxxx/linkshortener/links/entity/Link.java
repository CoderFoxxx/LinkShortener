package me.twintailedfoxxx.linkshortener.links.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "links")
@Getter
@Setter
@RequiredArgsConstructor
public class Link {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(name = "long_url", nullable = false)
    private String longUrl;

    @Column(name = "author_id")
    private UUID authorId;

    @Column(name = "one_time", nullable = false)
    private boolean isOneTime;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column
    private Instant createdAt;

    @Column(name = "used_at")
    private Instant lastUsedAt;

    private Link(Long id, String code, String longUrl, UUID authorId, boolean isOneTime, Instant createdAt, Instant expiresAt,
                 Instant lastUsedAt) {
        this.id = id;
        this.code = code;
        this.longUrl = longUrl;
        this.isOneTime = isOneTime;
        this.authorId = authorId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.lastUsedAt = lastUsedAt;
    }

    public Link(String code, String longUrl, Instant createdAt) {
        this(null, code, longUrl, null, false, createdAt, null, null);
    }

    public Link(String code, String longUrl, UUID authorId) {
        this(null, code, longUrl, authorId, false, Instant.now(), null, null);
    }

    public Link(String code, String longUrl, UUID authorId, boolean isOneTime, Instant expiresAt) {
        this(null, code, longUrl, authorId, isOneTime, Instant.now(), expiresAt, null);
    }

    public Link(String code, String longUrl, UUID authorId, Instant expiresAt) {
        this(null, code, longUrl, authorId, false, Instant.now(), expiresAt,  null);
    }

    public Link(String code, String longUrl) {
        this(null, code, longUrl, null, false,
                Instant.now(), null, null);
    }
}