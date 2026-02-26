-- ============================================================
-- India Public Transport Tracker — Database Schema
-- PostgreSQL 16+
-- Optimized for ~35M stop_times, ~60M total rows
-- ============================================================

-- 1. Transports (cities)
CREATE TABLE IF NOT EXISTS transports (
    id              BIGSERIAL PRIMARY KEY,
    city_name       VARCHAR(100) NOT NULL UNIQUE,
    agency_name     VARCHAR(200),
    gtfs_url        TEXT,
    timezone        VARCHAR(50) NOT NULL DEFAULT 'Asia/Kolkata',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 2. Stops
CREATE TABLE IF NOT EXISTS stops (
    id              BIGSERIAL PRIMARY KEY,
    transport_id    BIGINT NOT NULL REFERENCES transports(id) ON DELETE CASCADE,
    gtfs_stop_id    VARCHAR(100) NOT NULL,
    stop_name       VARCHAR(300) NOT NULL,
    stop_lat        DOUBLE PRECISION,
    stop_lon        DOUBLE PRECISION,
    location_type   SMALLINT DEFAULT 0,
    parent_station  VARCHAR(100),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (transport_id, gtfs_stop_id)
);

-- 3. Routes
CREATE TABLE IF NOT EXISTS routes (
    id              BIGSERIAL PRIMARY KEY,
    transport_id    BIGINT NOT NULL REFERENCES transports(id) ON DELETE CASCADE,
    gtfs_route_id   VARCHAR(100) NOT NULL,
    route_short_name VARCHAR(100),
    route_long_name  VARCHAR(500),
    route_type      SMALLINT NOT NULL DEFAULT 3,
    route_color     VARCHAR(10),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (transport_id, gtfs_route_id)
);

-- 4. Calendar (service days)
CREATE TABLE IF NOT EXISTS calendar (
    id              BIGSERIAL PRIMARY KEY,
    transport_id    BIGINT NOT NULL REFERENCES transports(id) ON DELETE CASCADE,
    gtfs_service_id VARCHAR(100) NOT NULL,
    monday          BOOLEAN NOT NULL DEFAULT FALSE,
    tuesday         BOOLEAN NOT NULL DEFAULT FALSE,
    wednesday       BOOLEAN NOT NULL DEFAULT FALSE,
    thursday        BOOLEAN NOT NULL DEFAULT FALSE,
    friday          BOOLEAN NOT NULL DEFAULT FALSE,
    saturday        BOOLEAN NOT NULL DEFAULT FALSE,
    sunday          BOOLEAN NOT NULL DEFAULT FALSE,
    start_date      DATE NOT NULL,
    end_date        DATE NOT NULL,
    UNIQUE (transport_id, gtfs_service_id)
);

-- 5. Trips
CREATE TABLE IF NOT EXISTS trips (
    id              BIGSERIAL PRIMARY KEY,
    transport_id    BIGINT NOT NULL REFERENCES transports(id) ON DELETE CASCADE,
    route_id        BIGINT NOT NULL REFERENCES routes(id) ON DELETE CASCADE,
    calendar_id     BIGINT REFERENCES calendar(id) ON DELETE SET NULL,
    gtfs_trip_id    VARCHAR(100) NOT NULL,
    trip_headsign   VARCHAR(300),
    direction_id    SMALLINT,
    UNIQUE (transport_id, gtfs_trip_id)
);

-- 6. Stop Times (~35M rows — most critical table)
CREATE TABLE IF NOT EXISTS stop_times (
    id              BIGSERIAL PRIMARY KEY,
    trip_id         BIGINT NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    stop_id         BIGINT NOT NULL REFERENCES stops(id) ON DELETE CASCADE,
    arrival_time    INTEGER NOT NULL,   -- seconds from midnight (supports >86400 for overnight)
    departure_time  INTEGER NOT NULL,   -- seconds from midnight
    stop_sequence   INTEGER NOT NULL,
    pickup_type     SMALLINT DEFAULT 0,
    drop_off_type   SMALLINT DEFAULT 0
);

-- 7. Users
CREATE TABLE IF NOT EXISTS users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    telegram_chat_id VARCHAR(50),
    discord_webhook_url TEXT,
    quiet_start     INTEGER DEFAULT 79200,  -- 22:00 in seconds
    quiet_end       INTEGER DEFAULT 25200,  -- 07:00 in seconds
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 8. Subscriptions
CREATE TABLE IF NOT EXISTS subscriptions (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    stop_id         BIGINT NOT NULL REFERENCES stops(id) ON DELETE CASCADE,
    route_id        BIGINT REFERENCES routes(id) ON DELETE CASCADE,
    notify_minutes_before INTEGER NOT NULL DEFAULT 5,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 9. Notification Log (deduplication)
CREATE TABLE IF NOT EXISTS notification_log (
    id              BIGSERIAL PRIMARY KEY,
    subscription_id BIGINT NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE,
    trip_id         BIGINT NOT NULL REFERENCES trips(id) ON DELETE CASCADE,
    stop_time_id    BIGINT NOT NULL REFERENCES stop_times(id) ON DELETE CASCADE,
    channel         VARCHAR(20) NOT NULL, -- 'telegram' or 'discord'
    sent_at         TIMESTAMP NOT NULL DEFAULT NOW(),
    success         BOOLEAN NOT NULL DEFAULT TRUE,
    error_message   TEXT
);

-- ============================================================
-- INDEXES — Critical for performance at scale
-- ============================================================

-- stop_times: primary lookup indexes
CREATE INDEX IF NOT EXISTS idx_stop_times_trip_seq
    ON stop_times (trip_id, stop_sequence);

CREATE INDEX IF NOT EXISTS idx_stop_times_stop_id
    ON stop_times (stop_id);

CREATE INDEX IF NOT EXISTS idx_stop_times_arrival
    ON stop_times (arrival_time);

-- Combined index for notification scheduler: find upcoming departures at subscribed stops
CREATE INDEX IF NOT EXISTS idx_stop_times_stop_arrival
    ON stop_times (stop_id, arrival_time);

-- stops
CREATE INDEX IF NOT EXISTS idx_stops_transport
    ON stops (transport_id);

CREATE INDEX IF NOT EXISTS idx_stops_name
    ON stops (transport_id, stop_name);

-- routes
CREATE INDEX IF NOT EXISTS idx_routes_transport
    ON routes (transport_id);

CREATE INDEX IF NOT EXISTS idx_routes_short_name
    ON routes (transport_id, route_short_name);

-- trips
CREATE INDEX IF NOT EXISTS idx_trips_route
    ON trips (route_id);

CREATE INDEX IF NOT EXISTS idx_trips_calendar
    ON trips (calendar_id);

-- subscriptions
CREATE INDEX IF NOT EXISTS idx_subscriptions_user
    ON subscriptions (user_id);

CREATE INDEX IF NOT EXISTS idx_subscriptions_stop
    ON subscriptions (stop_id);

CREATE INDEX IF NOT EXISTS idx_subscriptions_active
    ON subscriptions (active) WHERE active = TRUE;

-- notification_log: deduplication
CREATE INDEX IF NOT EXISTS idx_notification_log_dedup
    ON notification_log (subscription_id, trip_id, stop_time_id);

CREATE INDEX IF NOT EXISTS idx_notification_log_sent_at
    ON notification_log (sent_at);
