package me.twintailedfoxxx.linkshortener.analytics.service;

import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class AnalyticsService {
    private final ClickEventRepository repository;

    public AnalyticsService(ClickEventRepository repository) {
        this.repository = repository;
    }

    public List<TopLinkItem> getTopLinks(int limit) {
        int clamped = Math.max(1, Math.min(limit, 50));
        return repository.findTopLinks(clamped);
    }

    public SummaryResponse getSummary(String code, boolean excludeBots) {
        return repository.getSummary(code, excludeBots);
    }

    public List<TimeseriesPoint> getTimeseries(String code, String range, boolean excludeBots) {
        return switch (range == null ? "7d" : range.toLowerCase()) {
            case "24h" -> repository.findHourlyClicks(code, 24, excludeBots);
            case "30d" -> repository.findDailyClicks(code, 30, excludeBots);
            case "90d" -> repository.findDailyClicks(code, 90, excludeBots);
            default -> repository.findDailyClicks(code, 7, excludeBots);
        };
    }

    public List<TimeseriesPoint> getPeakHours(String code, boolean excludeBots) {
        return repository.findPeakHours(code, excludeBots);
    }

    public BreakdownResponse getBreakdown(String code, boolean excludeBots) {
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
