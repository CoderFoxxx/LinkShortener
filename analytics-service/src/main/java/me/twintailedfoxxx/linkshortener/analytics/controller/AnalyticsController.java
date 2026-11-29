package me.twintailedfoxxx.linkshortener.analytics.controller;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/top")
    public List<AnalyticsService.TopLinkItem> topLinks(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(name = "limit", defaultValue = "10") int limit) {
        return analyticsService.getTopLinksForUser(userId, limit);
    }

    @GetMapping("/{code}/summary")
    public AnalyticsService.SummaryResponse summary(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(name = "excludeBots", defaultValue = "false") boolean excludeBots) {
        return analyticsService.getSummary(code, userId, excludeBots);
    }

    @GetMapping("/{code}/timeseries")
    public List<AnalyticsService.TimeseriesPoint> timeseries(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(name = "range", defaultValue = "7d") String range,
            @RequestParam(name = "excludeBots", defaultValue = "false") boolean excludeBots) {
        return analyticsService.getTimeseries(code, userId, range, excludeBots);
    }

    @GetMapping("/{code}/hourly")
    public List<AnalyticsService.TimeseriesPoint> peakHours(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(name = "excludeBots", defaultValue = "false") boolean excludeBots) {
        return analyticsService.getPeakHours(code, userId, excludeBots);
    }

    @GetMapping("/{code}/breakdown")
    public AnalyticsService.BreakdownResponse breakdown(
            @PathVariable("code") String code,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam(name = "excludeBots", defaultValue = "false") boolean excludeBots) {
        return analyticsService.getBreakdown(code, userId, excludeBots);
    }
}
