package me.twintailedfoxxx.linkshortener.analytics.repository;

import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.BreakdownItem;
import me.twintailedfoxxx.linkshortener.analytics.service.AnalyticsService.TimeseriesPoint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

@Repository
public class ClickEventRepository {
    private final JdbcTemplate jdbcTemplate;

    public ClickEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String code, Instant clickedAt, String referrer, String deviceType, String browser, String ipHash) {
        jdbcTemplate.update(
                "INSERT INTO click_events (code, clicked_at, referrer, device_type, browser, ip_hash) VALUES (?, ?, ?, ?, ?, ?)",
                code, Timestamp.from(clickedAt), referrer, deviceType, browser, ipHash
        );
    }

    public long countByCode(String code) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT count() FROM click_events WHERE code = ?",
                Long.class,
                code
        );
        return count != null ? count : 0L;
    }

    public long countDistinctVisitorsByCode(String code) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT uniqExact(ip_hash) FROM click_events WHERE code = ? AND ip_hash != ''",
                Long.class,
                code
        );
        return count != null ? count : 0L;
    }

    public long countLast24hByCode(String code) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT count() FROM click_events WHERE code = ? AND clicked_at >= now() - INTERVAL 24 HOUR",
                Long.class,
                code
        );
        return count != null ? count : 0L;
    }

    public List<TimeseriesPoint> findDailyClicks(String code, int days) {
        return jdbcTemplate.query(
                """
                SELECT formatDateTime(toDate(clicked_at), '%Y-%m-%d') AS day, count() AS clicks
                FROM click_events
                WHERE code = ? AND clicked_at >= now() - INTERVAL ? DAY
                GROUP BY day
                ORDER BY day
                """,
                (rs, rowNum) -> new TimeseriesPoint(rs.getString("day"), rs.getLong("clicks")),
                code, days
        );
    }

    public List<BreakdownItem> countByReferrer(String code) {
        return countByColumn("referrer", code);
    }

    public List<BreakdownItem> countByDeviceType(String code) {
        return countByColumn("device_type", code);
    }

    public List<BreakdownItem> countByBrowser(String code) {
        return countByColumn("browser", code);
    }

    private List<BreakdownItem> countByColumn(String column, String code) {
        String sql = "SELECT " + column + " AS label, count() AS cnt FROM click_events WHERE code = ? GROUP BY label ORDER BY cnt DESC LIMIT 10";
        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new BreakdownItem(rs.getString("label"), rs.getLong("cnt")),
                code
        );
    }
}
