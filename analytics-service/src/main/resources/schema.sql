CREATE TABLE IF NOT EXISTS click_events (
    code String,
    clicked_at DateTime64(3, 'UTC'),
    referrer String,
    device_type String,
    browser String,
    os String DEFAULT 'Unknown',
    language String DEFAULT 'Unknown',
    country String DEFAULT 'Unknown',
    utm_source String DEFAULT '',
    utm_medium String DEFAULT '',
    utm_campaign String DEFAULT '',
    cache_hit UInt8 DEFAULT 0,
    latency_ms UInt32 DEFAULT 0,
    ip_hash String
) ENGINE = MergeTree()
ORDER BY (code, clicked_at);

ALTER TABLE click_events ADD COLUMN IF NOT EXISTS os String DEFAULT 'Unknown';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS language String DEFAULT 'Unknown';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS country String DEFAULT 'Unknown';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS utm_source String DEFAULT '';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS utm_medium String DEFAULT '';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS utm_campaign String DEFAULT '';
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS cache_hit UInt8 DEFAULT 0;
ALTER TABLE click_events ADD COLUMN IF NOT EXISTS latency_ms UInt32 DEFAULT 0;
