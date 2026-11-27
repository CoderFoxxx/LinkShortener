package me.twintailedfoxxx.linkshortener.analytics.service;

import me.twintailedfoxxx.linkshortener.analytics.repository.ClickEventRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AnalyticsService {
    private final ClickEventRepository repository;

    public AnalyticsService(ClickEventRepository repository) {
        this.repository = repository;
    }

    public SummaryResponse getSummary(String code) {
        long total = repository.countByCode(code);
        long unique = repository.countDistinctVisitorsByCode(code);
        long last24h = repository.countLast24hByCode(code);
        return new SummaryResponse(code, total, unique, last24h);
    }

    public List<TimeseriesPoint> getTimeseries(String code, int days) {
        int clampedDays = Math.max(1, Math.min(days, 90));
        return repository.findDailyClicks(code, clampedDays);
    }

    public BreakdownResponse getBreakdown(String code) {
        return new BreakdownResponse(
                repository.countByReferrer(code),
                repository.countByDeviceType(code),
                repository.countByBrowser(code)
        );
    }

    public record SummaryResponse(String code, long totalClicks, long uniqueVisitors, long last24hClicks) {}
    public record TimeseriesPoint(String date, long clicks) {}
    public record BreakdownItem(String label, long count) {}
    public record BreakdownResponse(List<BreakdownItem> referrers, List<BreakdownItem> devices, List<BreakdownItem> browsers) {}
}
