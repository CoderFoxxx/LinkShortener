package me.twintailedfoxxx.linkshortener.analytics.service;

import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AnalyticsService {
    private final ClickEventRepository repository;
    private final RestClient restClient;

    public AnalyticsService(
            ClickEventRepository repository,
            RestClient.Builder restClientBuilder,
            @Value("${links-service.uri:http://links-service:8081}") String linksServiceUri) {
        this.repository = repository;
        this.restClient = restClientBuilder.baseUrl(linksServiceUri).build();
    }

    public List<TopLinkItem> getTopLinksForUser(UUID userId, int limit) {
        int clamped = Math.max(1, Math.min(limit, 50));
        List<String> codes = restClient.get()
                .uri("/internal/links/author/{authorId}", userId)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return repository.findTopLinksForCodes(codes, clamped);
    }

    public SummaryResponse getSummary(String code, UUID userId, boolean excludeBots) {
        assertOwnership(code, userId);
        return repository.getSummary(code, excludeBots);
    }

    public List<TimeseriesPoint> getTimeseries(String code, UUID userId, String range, boolean excludeBots) {
        assertOwnership(code, userId);
        return switch (range == null ? "7d" : range.toLowerCase()) {
            case "24h" -> repository.findHourlyClicks(code, 24, excludeBots);
            case "30d" -> repository.findDailyClicks(code, 30, excludeBots);
            case "90d" -> repository.findDailyClicks(code, 90, excludeBots);
            default -> repository.findDailyClicks(code, 7, excludeBots);
        };
    }

    public List<TimeseriesPoint> getPeakHours(String code, UUID userId, boolean excludeBots) {
        assertOwnership(code, userId);
        return repository.findPeakHours(code, excludeBots);
    }

    public BreakdownResponse getBreakdown(String code, UUID userId, boolean excludeBots) {
        assertOwnership(code, userId);
        return new BreakdownResponse(
                repository.countByColumn("referrer", code, excludeBots, false),
                repository.countByColumn("device_type", code, excludeBots, false),
                repository.countByColumn("browser", code, excludeBots, false),
                repository.countByColumn("os", code, excludeBots, false),
                repository.countByColumn("language", code, excludeBots, false),
                repository.countByColumn("country", code, excludeBots, false),
                repository.countByColumn("utm_source", code, excludeBots, true),
                repository.countByColumn("utm_campaign", code, excludeBots, true)
        );
    }

    private void assertOwnership(String code, UUID userId) {
        UUID ownerId;
        try {
            ownerId = restClient.get()
                    .uri("/internal/links/{code}/owner", code)
                    .retrieve()
                    .body(UUID.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Link not found");
        }

        if (ownerId == null || !ownerId.equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not have access to analytics for this link");
        }
    }

    public record TopLinkItem(String code, long totalClicks, long uniqueVisitors, Instant lastClickedAt) {}

    public record SummaryResponse(
            String code,
            long totalClicks,
            long uniqueVisitors,
            long last24hClicks,
            long previous24hClicks,
            double trendPercent,
            long humanClicks,
            long botClicks,
            double cacheHitRate,
            double avgLatencyMs,
            double p95LatencyMs,
            Instant firstClickedAt,
            Instant lastClickedAt
    ) {}

    public record TimeseriesPoint(String date, long clicks) {}
    public record BreakdownItem(String label, long count) {}

    public record BreakdownResponse(
            List<BreakdownItem> referrers,
            List<BreakdownItem> devices,
            List<BreakdownItem> browsers,
            List<BreakdownItem> operatingSystems,
            List<BreakdownItem> languages,
            List<BreakdownItem> countries,
            List<BreakdownItem> utmSources,
            List<BreakdownItem> utmCampaigns
    ) {}
}
