package me.twintailedfoxxx.linkshortener.identity.dto;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String username,
    Instant createdAt
) { }
