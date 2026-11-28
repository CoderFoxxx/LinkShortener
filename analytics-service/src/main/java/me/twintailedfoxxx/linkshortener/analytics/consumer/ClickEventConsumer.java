package me.twintailedfoxxx.linkshortener.analytics.consumer;

import me.twintailedfoxxx.linkshortener.analytics.event.ClickEvent;
import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.time.Instant;

@Component
public class ClickEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(ClickEventConsumer.class);

    private final ClickEventRepository repository;
    private final ObjectMapper objectMapper;

    public ClickEventConsumer(ClickEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "link-clicks", groupId = "analytics-service")
    public void consume(String payload) {
        ClickEvent event;
        try {
            event = objectMapper.readValue(payload, ClickEvent.class);
        } catch (Exception ex) {
            log.warn("Failed to deserialize click event: {}", ex.getMessage());
            return;
        }
        consume(event);
    }

    void consume(ClickEvent event) {
        if (event == null || event.code() == null || event.code().isBlank()) {
            return;
        }

        Instant timestamp = event.clickedAt() != null ? event.clickedAt() : Instant.now();
        repository.save(
                event.code(),
                timestamp,
                normalizeReferrer(event.referrer()),
                detectDeviceType(event.userAgent()),
                detectBrowser(event.userAgent()),
                detectOs(event.userAgent()),
                normalizeLanguage(event.language()),
                normalizeCountry(event.country()),
                nullToEmpty(event.utmSource()),
                nullToEmpty(event.utmMedium()),
                nullToEmpty(event.utmCampaign()),
                Boolean.TRUE.equals(event.cacheHit()),
                event.latencyMs() != null ? Math.max(0L, event.latencyMs()) : 0L,
                nullToEmpty(event.ipHash())
        );
    }

    String normalizeReferrer(String rawReferrer) {
        if (rawReferrer == null || rawReferrer.isBlank()) {
            return "Direct";
        }
        try {
            String host = URI.create(rawReferrer.trim()).getHost();
            return (host != null && !host.isBlank()) ? host.toLowerCase() : "Direct";
        } catch (IllegalArgumentException ex) {
            return "Direct";
        }
    }

    String detectDeviceType(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        String ua = userAgent.toLowerCase();
        if (ua.contains("bot") || ua.contains("crawler") || ua.contains("spider") || ua.contains("curl")) {
            return "Bot";
        }
        if (ua.contains("tablet") || ua.contains("ipad")) {
            return "Tablet";
        }
        if (ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")) {
            return "Mobile";
        }
        return "Desktop";
    }

    String detectBrowser(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        String ua = userAgent.toLowerCase();
        if (ua.contains("edg/")) return "Edge";
        if (ua.contains("opr/") || ua.contains("opera")) return "Opera";
        if (ua.contains("firefox/")) return "Firefox";
        if (ua.contains("chrome/") && !ua.contains("edg/")) return "Chrome";
        if (ua.contains("safari/") && !ua.contains("chrome/")) return "Safari";
        if (ua.contains("curl")) return "curl";
        return "Other";
    }

    String detectOs(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return "Unknown";
        }
        String ua = userAgent.toLowerCase();
        if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ios")) return "iOS";
        if (ua.contains("android")) return "Android";
        if (ua.contains("windows")) return "Windows";
        if (ua.contains("mac os x") || ua.contains("macintosh")) return "macOS";
        if (ua.contains("linux")) return "Linux";
        return "Other";
    }

    String normalizeLanguage(String acceptLanguage) {
        if (acceptLanguage == null || acceptLanguage.isBlank()) {
            return "Unknown";
        }
        String primary = acceptLanguage.split(",")[0].split(";")[0].trim();
        if (primary.isEmpty()) return "Unknown";
        return primary.split("-")[0].toLowerCase();
    }

    String normalizeCountry(String country) {
        if (country == null || country.isBlank()) {
            return "Unknown";
        }
        return country.trim().toUpperCase();
    }

    private String nullToEmpty(String value) {
        return value != null ? value.trim() : "";
    }
}
