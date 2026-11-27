package me.twintailedfoxxx.linkshortener.analytics.controller;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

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
    void summary_returnsSummaryJson() throws Exception {
        when(analyticsService.getSummary("AbCd1234"))
                .thenReturn(new AnalyticsService.SummaryResponse("AbCd1234", 42, 19, 7));

        mockMvc.perform(get("/api/analytics/AbCd1234/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AbCd1234"))
                .andExpect(jsonPath("$.totalClicks").value(42))
                .andExpect(jsonPath("$.uniqueVisitors").value(19))
                .andExpect(jsonPath("$.last24hClicks").value(7));
    }

    @Test
    void timeseries_returnsDailyPoints() throws Exception {
        when(analyticsService.getTimeseries("AbCd1234", 7))
                .thenReturn(List.of(new AnalyticsService.TimeseriesPoint("2026-11-27", 12)));

        mockMvc.perform(get("/api/analytics/AbCd1234/timeseries").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2026-11-27"))
                .andExpect(jsonPath("$[0].clicks").value(12));
    }

    @Test
    void breakdown_returnsReferrersDevicesBrowsers() throws Exception {
        when(analyticsService.getBreakdown("AbCd1234"))
                .thenReturn(new AnalyticsService.BreakdownResponse(
                        List.of(new AnalyticsService.BreakdownItem("Direct", 10)),
                        List.of(new AnalyticsService.BreakdownItem("Desktop", 8)),
                        List.of(new AnalyticsService.BreakdownItem("Chrome", 6))
                ));

        mockMvc.perform(get("/api/analytics/AbCd1234/breakdown"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referrers[0].label").value("Direct"))
                .andExpect(jsonPath("$.devices[0].label").value("Desktop"))
                .andExpect(jsonPath("$.browsers[0].label").value("Chrome"));
    }
}
