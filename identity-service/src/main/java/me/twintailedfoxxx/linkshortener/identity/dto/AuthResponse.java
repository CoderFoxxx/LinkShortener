package me.twintailedfoxxx.linkshortener.identity.dto;

import java.time.Instant;

public record AuthResponse(
    String accessToken,
    String refreshToken
) {}
