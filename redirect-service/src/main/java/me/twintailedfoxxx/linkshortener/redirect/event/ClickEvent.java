package me.twintailedfoxxx.linkshortener.redirect.event;

import java.time.Instant;

public record ClickEvent(
        String code,
        String linkOwner,
        Instant clickedAt,
        String referrer,
        String userAgent,
        String ipHash,
        String language,
        String country,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        boolean cacheHit,
        long latencyMs
) {
}
