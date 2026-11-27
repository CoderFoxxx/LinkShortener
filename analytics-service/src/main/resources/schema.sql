CREATE TABLE IF NOT EXISTS click_events (
    code String,
    clicked_at DateTime64(3, 'UTC'),
    referrer String,
    device_type String,
    browser String,
    ip_hash String
) ENGINE = MergeTree()
ORDER BY (code, clicked_at);
