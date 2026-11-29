package me.twintailedfoxxx.linkshortener.analytics.repository;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.BreakdownItem;
import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.SummaryResponse;
import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.TimeseriesPoint;
import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.TopLinkItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Repository
public class ClickEventRepository {
    private final JdbcTemplate jdbcTemplate;

    public ClickEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(
            String code,
            Instant clickedAt,
            String referrer,
            String deviceType,
            String browser,
            String os,
            String language,
            String country,
            String utmSource,
            String utmMedium,
            String utmCampaign,
            boolean cacheHit,
            long latencyMs,
            String ipHash) {
        jdbcTemplate.update(
                """
                INSERT INTO click_events
                    (code, clicked_at, referrer, device_type, browser, os, language, country,
                     utm_source, utm_medium, utm_campaign, cache_hit, latency_ms, ip_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                code, Timestamp.from(clickedAt), referrer, deviceType, browser, os, language, country,
                utmSource, utmMedium, utmCampaign, cacheHit ? 1 : 0, latencyMs, ipHash
        );
    }

    public List<TopLinkItem> findTopLinksForCodes(List<String> codes, int limit) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", Collections.nCopies(codes.size(), "?"));
        String sql = """
                SELECT code,
                       count() AS total_clicks,
                       uniqExactIf(ip_hash, ip_hash != '') AS unique_visitors,
                       max(clicked_at) AS last_clicked_at
                FROM click_events
                WHERE code IN (""" + placeholders + """
                )
                GROUP BY code
                ORDER BY total_clicks DESC
                LIMIT ?
                """;
        List<Object> params = new ArrayList<>(codes);
        params.add(limit);
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Timestamp ts = rs.getTimestamp("last_clicked_at");
                    return new TopLinkItem(
                            rs.getString("code"),
                            rs.getLong("total_clicks"),
                            rs.getLong("unique_visitors"),
                            ts != null ? ts.toInstant() : null
                    );
                },
                params.toArray()
        );
    }

    public List<TopLinkItem> findTopLinks(int limit) {
        return jdbcTemplate.query(
                """
                SELECT code,
                       count() AS total_clicks,
                       uniqExactIf(ip_hash, ip_hash != '') AS unique_visitors,
                       max(clicked_at) AS last_clicked_at
                FROM click_events
                GROUP BY code
                ORDER BY total_clicks DESC
                LIMIT ?
                """,
                (rs, rowNum) -> {
                    Timestamp ts = rs.getTimestamp("last_clicked_at");
                    return new TopLinkItem(
                            rs.getString("code"),
                            rs.getLong("total_clicks"),
                            rs.getLong("unique_visitors"),
                            ts != null ? ts.toInstant() : null
                    );
                },
                limit
        );
    }

    public SummaryResponse getSummary(String code, boolean excludeBots) {
        String botFilter = excludeBots ? " AND device_type != 'Bot'" : "";
        return jdbcTemplate.queryForObject(
                """
                SELECT
                    countIf(1 = 1""" + botFilter + """
                ) AS total_clicks,
                    uniqExactIf(ip_hash, ip_hash != ''""" + botFilter + """
                ) AS unique_visitors,
                    countIf(clicked_at >= now() - INTERVAL 24 HOUR""" + botFilter + """
                ) AS last_24h,
                    countIf(clicked_at >= now() - INTERVAL 48 HOUR AND clicked_at < now() - INTERVAL 24 HOUR""" + botFilter + """
                ) AS prev_24h,
                    countIf(device_type != 'Bot') AS human_clicks,
                    countIf(device_type = 'Bot') AS bot_clicks,
                    if(count() = 0, 0.0, round(countIf(cache_hit = 1) * 100.0 / count(), 1)) AS cache_hit_rate,
                    if(count() = 0, 0.0, round(avg(latency_ms), 1)) AS avg_latency,
                    if(count() = 0, 0.0, round(quantile(0.95)(latency_ms), 1)) AS p95_latency,
                    min(clicked_at) AS first_clicked_at,
                    max(clicked_at) AS last_clicked_at
                FROM click_events
                WHERE code = ?
                """,
                (rs, rowNum) -> {
                    long total = rs.getLong("total_clicks");
                    long last24h = rs.getLong("last_24h");
                    long prev24h = rs.getLong("prev_24h");
                    Double trend = prev24h > 0
                            ? Math.round(((last24h - prev24h) * 1000.0 / prev24h)) / 10.0
                            : (last24h > 0 ? 100.0 : 0.0);
                    Timestamp firstTs = rs.getTimestamp("first_clicked_at");
                    Timestamp lastTs = rs.getTimestamp("last_clicked_at");
                    return new SummaryResponse(
                            code,
                            total,
                            rs.getLong("unique_visitors"),
                            last24h,
                            prev24h,
                            trend,
                            rs.getLong("human_clicks"),
                            rs.getLong("bot_clicks"),
                            rs.getDouble("cache_hit_rate"),
                            rs.getDouble("avg_latency"),
                            rs.getDouble("p95_latency"),
                            total > 0 && firstTs != null ? firstTs.toInstant() : null,
                            total > 0 && lastTs != null ? lastTs.toInstant() : null
                    );
                },
                code
        );
    }

    public List<TimeseriesPoint> findHourlyClicks(String code, int hours, boolean excludeBots) {
        String botFilter = excludeBots ? " AND device_type != 'Bot'" : "";
        return jdbcTemplate.query(
                """
                SELECT formatDateTime(toStartOfHour(clicked_at), '%m-%d %H:00') AS bucket, count() AS clicks
                FROM click_events
                WHERE code = ? AND clicked_at >= now() - INTERVAL ? HOUR""" + botFilter + """

                GROUP BY toStartOfHour(clicked_at), bucket
                ORDER BY toStartOfHour(clicked_at)
                """,
                (rs, rowNum) -> new TimeseriesPoint(rs.getString("bucket"), rs.getLong("clicks")),
                code, hours
        );
    }

    public List<TimeseriesPoint> findDailyClicks(String code, int days, boolean excludeBots) {
        String botFilter = excludeBots ? " AND device_type != 'Bot'" : "";
        return jdbcTemplate.query(
                """
                SELECT formatDateTime(toDate(clicked_at), '%Y-%m-%d') AS day, count() AS clicks
                FROM click_events
                WHERE code = ? AND clicked_at >= now() - INTERVAL ? DAY""" + botFilter + """

                GROUP BY day
                ORDER BY day
                """,
                (rs, rowNum) -> new TimeseriesPoint(rs.getString("day"), rs.getLong("clicks")),
                code, days
        );
    }

    public List<TimeseriesPoint> findPeakHours(String code, boolean excludeBots) {
        String botFilter = excludeBots ? " AND device_type != 'Bot'" : "";
        return jdbcTemplate.query(
                """
                SELECT toHour(clicked_at) AS hr, count() AS clicks
                FROM click_events
                WHERE code = ?""" + botFilter + """

                GROUP BY hr
                ORDER BY hr
                """,
                (rs, rowNum) -> new TimeseriesPoint(String.format("%02d:00", rs.getInt("hr")), rs.getLong("clicks")),
                code
        );
    }

    public List<BreakdownItem> countByColumn(String column, String code, boolean excludeBots, boolean ignoreEmpty) {
        String botFilter = excludeBots ? " AND device_type != 'Bot'" : "";
        String emptyFilter = ignoreEmpty ? " AND " + column + " != ''" : "";
        String sql = "SELECT " + column + " AS label, count() AS cnt FROM click_events WHERE code = ?"
                + botFilter + emptyFilter + " GROUP BY label ORDER BY cnt DESC LIMIT 10";
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new BreakdownItem(rs.getString("label"), rs.getLong("cnt")),
                code
        );
    }
}
