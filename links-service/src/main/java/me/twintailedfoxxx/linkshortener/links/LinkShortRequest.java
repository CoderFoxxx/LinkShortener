package me.twintailedfoxxx.linkshortener.links;

public record LinkShortRequest(
    String longUrl,
    boolean isOneTime,
    Long ttlInMinutes
) {}
