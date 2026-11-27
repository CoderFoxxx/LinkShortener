package me.twintailedfoxxx.linkshortener.redirect.event;

import java.time.Instant;

public record ClickEvent(
        String code,
        Instant clickedAt,
        String referrer,
        String userAgent,
        String ipHash
) {
}
