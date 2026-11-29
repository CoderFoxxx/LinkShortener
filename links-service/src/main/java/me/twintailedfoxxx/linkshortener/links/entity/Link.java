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

    @Column
    private Instant createdAt;

    private Link(Long id, String code, String longUrl, UUID authorId, Instant createdAt) {
        this.id = id;
        this.code = code;
        this.longUrl = longUrl;
        this.authorId = authorId;
        this.createdAt = createdAt;
    }

    public Link(String code, String longUrl, Instant createdAt) {
        this(null, code, longUrl, null, createdAt);
    }
    public Link(String code, String longUrl, UUID authorId) {
        this(null, code, longUrl, authorId, Instant.now());
    }
    public Link(String code, String longUrl) {
        this(null, code, longUrl, null, Instant.now());
    }
}