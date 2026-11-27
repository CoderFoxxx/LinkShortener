package me.twintailedfoxxx.linkshortener.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "links")
public class Link {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(name = "long_url", nullable = false)
    private String longUrl;
    @Column
    private Instant createdAt;

    private Link(Long id, String code, String longUrl, Instant createdAt) {
        this.id = id;
        this.code = code;
        this.longUrl = longUrl;
        this.createdAt = createdAt;
    }

    public Link(String code, String longUrl, Instant createdAt) {
        this(null, code, longUrl, createdAt);
    }

    public Link(String code, String longUrl) {
        this(null, code, longUrl, Instant.now());
    }

    public Link() {}

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getLongUrl() {
        return longUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}