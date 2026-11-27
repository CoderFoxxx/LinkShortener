package me.twintailedfoxxx.linkshortener.links.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "links")
@Getter
@RequiredArgsConstructor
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
}