package me.twintailedfoxxx.linkshortener.analytics.event;

import java.time.Instant;

public record ClickEvent(
        String code,
        Instant clickedAt,
        String referrer,
        String userAgent,
        String ipHash,
        String language,
        String country,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        Boolean cacheHit,
        Long latencyMs
) {
}
