CREATE TABLE temp_control_history_record (
    id BIGSERIAL PRIMARY KEY,
    timestamp TIMESTAMPTZ NOT NULL,
    temperature_setpoint REAL NOT NULL,
    temperature REAL NOT NULL,
    -- NULL means that no device is active
    active_device VARCHAR(30),
    control_signal_percent REAL NOT NULL,
    CONSTRAINT chk_temp_control_history_record_control_signal_percent
        CHECK (control_signal_percent BETWEEN 0 AND 100)
);

CREATE INDEX idx_temp_control_history_record_timestamp
    ON temp_control_history_record (timestamp);
