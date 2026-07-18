CREATE TABLE monitors (
    id                     BIGSERIAL PRIMARY KEY,
    url                    VARCHAR(2048) NOT NULL,
    name                   VARCHAR(255),
    check_interval_seconds INTEGER NOT NULL DEFAULT 60,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE check_results (
    id                BIGSERIAL PRIMARY KEY,
    monitor_id        BIGINT NOT NULL REFERENCES monitors(id) ON DELETE CASCADE,
    status_code       INTEGER,
    response_time_ms  BIGINT,
    success           BOOLEAN NOT NULL,
    error_message     VARCHAR(1024),
    checked_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_check_results_monitor_id_checked_at
    ON check_results (monitor_id, checked_at DESC);
