package me.twintailedfoxxx.linkshortener.analytics.controller;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AnalyticsController.class)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalyticsService analyticsService;

    @Test
    void topLinks_returnsLeaderboard() throws Exception {
        when(analyticsService.getTopLinks(10))
                .thenReturn(List.of(new AnalyticsService.TopLinkItem("AbCd1234", 50, 22, Instant.parse("2026-11-27T12:00:00Z"))));

        mockMvc.perform(get("/api/analytics/top"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("AbCd1234"))
                .andExpect(jsonPath("$[0].totalClicks").value(50));
    }

    @Test
    void summary_returnsSummaryJson() throws Exception {
        when(analyticsService.getSummary("AbCd1234", false))
                .thenReturn(new AnalyticsService.SummaryResponse(
                        "AbCd1234", 42, 19, 7, 5, 40.0, 38, 4, 85.7, 3.2, 9.5,
                        Instant.parse("2026-11-20T10:00:00Z"), Instant.parse("2026-11-27T12:00:00Z")
                ));

        mockMvc.perform(get("/api/analytics/AbCd1234/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AbCd1234"))
                .andExpect(jsonPath("$.totalClicks").value(42))
                .andExpect(jsonPath("$.trendPercent").value(40.0))
                .andExpect(jsonPath("$.cacheHitRate").value(85.7));
    }

    @Test
    void timeseries_returnsPointsForRange() throws Exception {
        when(analyticsService.getTimeseries("AbCd1234", "24h", true))
                .thenReturn(List.of(new AnalyticsService.TimeseriesPoint("11-27 12:00", 12)));

        mockMvc.perform(get("/api/analytics/AbCd1234/timeseries")
                        .param("range", "24h")
                        .param("excludeBots", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("11-27 12:00"))
                .andExpect(jsonPath("$[0].clicks").value(12));
    }

    @Test
    void peakHours_returnsHourlyDistribution() throws Exception {
        when(analyticsService.getPeakHours("AbCd1234", false))
                .thenReturn(List.of(new AnalyticsService.TimeseriesPoint("14:00", 9)));

        mockMvc.perform(get("/api/analytics/AbCd1234/hourly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("14:00"))
                .andExpect(jsonPath("$[0].clicks").value(9));
    }

    @Test
    void breakdown_returnsAllDimensions() throws Exception {
        when(analyticsService.getBreakdown("AbCd1234", false))
                .thenReturn(new AnalyticsService.BreakdownResponse(
                        List.of(new AnalyticsService.BreakdownItem("Direct", 10)),
                        List.of(new AnalyticsService.BreakdownItem("Desktop", 8)),
                        List.of(new AnalyticsService.BreakdownItem("Chrome", 6)),
                        List.of(new AnalyticsService.BreakdownItem("Windows", 7)),
                        List.of(new AnalyticsService.BreakdownItem("en", 9)),
                        List.of(new AnalyticsService.BreakdownItem("US", 5)),
                        List.of(new AnalyticsService.BreakdownItem("twitter", 3)),
                        List.of(new AnalyticsService.BreakdownItem("launch", 3))
                ));

        mockMvc.perform(get("/api/analytics/AbCd1234/breakdown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingSystems[0].label").value("Windows"))
                .andExpect(jsonPath("$.languages[0].label").value("en"))
                .andExpect(jsonPath("$.utmSources[0].label").value("twitter"));
    }
}
