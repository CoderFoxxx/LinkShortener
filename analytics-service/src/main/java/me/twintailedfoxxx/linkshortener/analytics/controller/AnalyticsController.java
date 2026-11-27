package me.twintailedfoxxx.linkshortener.analytics.controller;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/{code}/summary")
    public AnalyticsService.SummaryResponse summary(@PathVariable("code") String code) {
        return analyticsService.getSummary(code);
    }

    @GetMapping("/{code}/timeseries")
    public List<AnalyticsService.TimeseriesPoint> timeseries(
            @PathVariable("code") String code,
            @RequestParam(name = "days", defaultValue = "7") int days) {
        return analyticsService.getTimeseries(code, days);
    }

    @GetMapping("/{code}/breakdown")
    public AnalyticsService.BreakdownResponse breakdown(@PathVariable("code") String code) {
        return analyticsService.getBreakdown(code);
    }
}
