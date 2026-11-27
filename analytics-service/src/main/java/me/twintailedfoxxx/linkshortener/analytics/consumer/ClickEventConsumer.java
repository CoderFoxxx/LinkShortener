package me.twintailedfoxxx.linkshortener.analytics.consumer;

import me.twintailedfoxxx.linkshortener.analytics.event.ClickEvent;
import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.time.Instant;

@Component
public class ClickEventConsumer {
    private final ClickEventRepository repository;

    public ClickEventConsumer(ClickEventRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "link-clicks", groupId = "analytics-service")
    public void consume(ClickEvent event) {
        if (event == null || event.code() == null || event.code().isBlank()) {
            return;
        }

        Instant timestamp = event.clickedAt() != null ? event.clickedAt() : Instant.now();
        String referrer = normalizeReferrer(event.referrer());
        String deviceType = detectDeviceType(event.userAgent());
        String browser = detectBrowser(event.userAgent());
        String ipHash = event.ipHash() != null ? event.ipHash() : "";

        repository.save(event.code(), timestamp, referrer, deviceType, browser, ipHash);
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
}
