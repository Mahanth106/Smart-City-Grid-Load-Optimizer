-- ============================================================
-- Smart City Utility Grid Load Optimizer — Database Schema
-- ============================================================

CREATE DATABASE IF NOT EXISTS smart_city_grid
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE smart_city_grid;

-- ============================================================
-- Substations
-- ============================================================
CREATE TABLE IF NOT EXISTS substations (
    substation_id   INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    max_load_kw     DECIMAL(10,2) NOT NULL,
    location        VARCHAR(255)
) ENGINE=InnoDB;

-- ============================================================
-- Zones
-- ============================================================
CREATE TABLE IF NOT EXISTS zones (
    zone_id         INT AUTO_INCREMENT PRIMARY KEY,
    zone_name       VARCHAR(100) NOT NULL UNIQUE,
    rated_capacity_kw DECIMAL(10,2) NOT NULL,
    substation_id   INT NOT NULL,
    geometry_json   JSON,
    active_offset_kw DECIMAL(10,2) DEFAULT 0.0,
    FOREIGN KEY (substation_id) REFERENCES substations(substation_id)
) ENGINE=InnoDB;

-- ============================================================
-- Meters
-- ============================================================
CREATE TABLE IF NOT EXISTS meters (
    meter_id        INT AUTO_INCREMENT PRIMARY KEY,
    zone_id         INT NOT NULL,
    consumer_type   ENUM('RESIDENTIAL','COMMERCIAL','INDUSTRIAL') NOT NULL,
    rated_load_kw   DECIMAL(8,2) NOT NULL,
    FOREIGN KEY (zone_id) REFERENCES zones(zone_id)
) ENGINE=InnoDB;

-- ============================================================
-- Meter Readings
-- ============================================================
CREATE TABLE IF NOT EXISTS meter_readings (
    reading_id      BIGINT AUTO_INCREMENT,
    meter_id        INT NOT NULL,
    reading_kw      DECIMAL(10,2) NOT NULL,
    recorded_ts     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (reading_id, recorded_ts),
    INDEX idx_meter_ts (meter_id, recorded_ts)
) ENGINE=InnoDB
PARTITION BY RANGE (TO_DAYS(recorded_ts)) (
    PARTITION p_2026_01 VALUES LESS THAN (TO_DAYS('2026-02-01')),
    PARTITION p_2026_02 VALUES LESS THAN (TO_DAYS('2026-03-01')),
    PARTITION p_2026_03 VALUES LESS THAN (TO_DAYS('2026-04-01')),
    PARTITION p_2026_04 VALUES LESS THAN (TO_DAYS('2026-05-01')),
    PARTITION p_2026_05 VALUES LESS THAN (TO_DAYS('2026-06-01')),
    PARTITION p_2026_06 VALUES LESS THAN (TO_DAYS('2026-07-01')),
    PARTITION p_future  VALUES LESS THAN MAXVALUE
);

-- ============================================================
-- Zone Load Summary
-- ============================================================
CREATE TABLE IF NOT EXISTS zone_load_summary (
    summary_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    zone_id         INT NOT NULL,
    window_start    DATETIME NOT NULL,
    window_end      DATETIME NOT NULL,
    total_load_kw   DECIMAL(12,2),
    peak_load_kw    DECIMAL(10,2),
    avg_load_kw     DECIMAL(10,2),
    UNIQUE KEY uq_zone_window (zone_id, window_start),
    FOREIGN KEY (zone_id) REFERENCES zones(zone_id)
) ENGINE=InnoDB;

-- ============================================================
-- Grid Alerts
-- ============================================================
CREATE TABLE IF NOT EXISTS grid_alerts (
    alert_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    zone_id         INT NOT NULL,
    alert_type      VARCHAR(30) NOT NULL,
    load_at_alert   DECIMAL(10,2),
    severity        VARCHAR(20) NOT NULL,
    created_ts      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_ts     DATETIME NULL,
    FOREIGN KEY (zone_id) REFERENCES zones(zone_id),
    INDEX idx_alert_created (created_ts),
    INDEX idx_alert_severity (severity, created_ts)
) ENGINE=InnoDB;

-- ============================================================
-- Operators
-- ============================================================
CREATE TABLE IF NOT EXISTS operators (
    operator_id     INT AUTO_INCREMENT PRIMARY KEY,
    name            VARCHAR(100) NOT NULL,
    role            VARCHAR(20) NOT NULL DEFAULT 'OPERATOR',
    password_hash   VARCHAR(255) NOT NULL,
    email           VARCHAR(150),
    created_ts      DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================
-- Load Transfer Plans
-- ============================================================
CREATE TABLE IF NOT EXISTS load_transfer_plans (
    plan_id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    from_zone       INT NOT NULL,
    to_zone         INT NOT NULL,
    transfer_kw     DECIMAL(10,2) NOT NULL,
    recommended_ts  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status          VARCHAR(20) DEFAULT 'PENDING',
    actioned_by     INT NULL,
    action_ts       DATETIME NULL,
    notes           TEXT,
    FOREIGN KEY (from_zone) REFERENCES zones(zone_id),
    FOREIGN KEY (to_zone) REFERENCES zones(zone_id),
    FOREIGN KEY (actioned_by) REFERENCES operators(operator_id),
    INDEX idx_plan_status (status, recommended_ts)
) ENGINE=InnoDB;

-- ============================================================
-- Operator Actions (Audit Trail)
-- ============================================================
CREATE TABLE IF NOT EXISTS operator_actions (
    action_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    operator_id     INT NOT NULL,
    action_type     VARCHAR(50) NOT NULL,
    entity_id       BIGINT,
    notes           TEXT,
    action_ts       DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (operator_id) REFERENCES operators(operator_id),
    INDEX idx_action_ts (action_ts)
) ENGINE=InnoDB;

-- ============================================================
-- Weather Data Cache (Extension)
-- ============================================================
CREATE TABLE IF NOT EXISTS weather_data (
    weather_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    location        VARCHAR(100) NOT NULL,
    temperature_c   DECIMAL(5,2),
    humidity_pct    DECIMAL(5,2),
    wind_speed_kmh  DECIMAL(6,2),
    cloud_cover_pct DECIMAL(5,2),
    solar_irradiance DECIMAL(8,2),
    recorded_ts     DATETIME NOT NULL,
    INDEX idx_weather_ts (location, recorded_ts)
) ENGINE=InnoDB;

-- ============================================================
-- Renewable Energy Sources (Extension)
-- ============================================================
CREATE TABLE IF NOT EXISTS renewable_sources (
    source_id       INT AUTO_INCREMENT PRIMARY KEY,
    zone_id         INT NOT NULL,
    source_type     VARCHAR(20) NOT NULL,
    rated_capacity_kw DECIMAL(10,2) NOT NULL,
    current_output_kw DECIMAL(10,2) DEFAULT 0,
    last_updated    DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (zone_id) REFERENCES zones(zone_id)
) ENGINE=InnoDB;

-- ============================================================
-- Stored Procedure: Aggregate Zone Load
-- ============================================================
DROP PROCEDURE IF EXISTS sp_aggregate_zone_load;

DELIMITER //
CREATE PROCEDURE sp_aggregate_zone_load(IN p_window_minutes INT)
BEGIN
    DECLARE v_window_start DATETIME;
    DECLARE v_window_end DATETIME;

    SET v_window_end = NOW();
    SET v_window_start = DATE_SUB(v_window_end, INTERVAL p_window_minutes MINUTE);

    INSERT INTO zone_load_summary (zone_id, window_start, window_end,
                                    total_load_kw, peak_load_kw, avg_load_kw)
    SELECT
        m.zone_id,
        v_window_start,
        v_window_end,
        (SUM(sub.avg_kw) + COALESCE(z.active_offset_kw, 0)) AS total_load_kw,
        MAX(sub.peak_kw) AS peak_load_kw,
        AVG(sub.avg_kw)  AS avg_load_kw
    FROM (
        SELECT meter_id, AVG(reading_kw) AS avg_kw, MAX(reading_kw) AS peak_kw
        FROM meter_readings
        WHERE recorded_ts BETWEEN v_window_start AND v_window_end
        GROUP BY meter_id
    ) sub
    JOIN meters m ON sub.meter_id = m.meter_id
    JOIN zones z ON m.zone_id = z.zone_id
    GROUP BY m.zone_id, z.active_offset_kw
    ON DUPLICATE KEY UPDATE
        total_load_kw = VALUES(total_load_kw),
        peak_load_kw  = VALUES(peak_load_kw),
        avg_load_kw   = VALUES(avg_load_kw);
END //
DELIMITER ;
