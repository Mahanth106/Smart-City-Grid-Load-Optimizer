package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.GridAlert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for grid_alerts table.
 */
public class GridAlertDAO {
  private static final Logger log = LoggerFactory.getLogger(GridAlertDAO.class);

  public long insertAlert(GridAlert alert) {
    String sql ="""
          INSERT INTO grid_alerts (zone_id, alert_type, load_at_alert, severity, created_ts)
          VALUES (?, ?, ?, ?, ?)
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

      ps.setInt(1, alert.getZoneId());
      ps.setString(2, alert.getAlertType());
      ps.setDouble(3, alert.getLoadAtAlert());
      ps.setString(4, alert.getSeverity());
      ps.setTimestamp(5, Timestamp.valueOf(
          alert.getCreatedTs() != null ? alert.getCreatedTs() : LocalDateTime.now()));
      ps.executeUpdate();

      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          long id = keys.getLong(1);
          alert.setAlertId(id);
          return id;
        }
      }
    } catch (SQLException e) {
      log.error("Error inserting alert", e);
    }
    return -1;
  }

  public void deleteAllAlerts() {
    String sql = "DELETE FROM grid_alerts";
    try (Connection conn = DatabaseConfig.getInstance().getConnection();
         Statement stmt = conn.createStatement()) {
      stmt.executeUpdate(sql);
    } catch (SQLException e) {
      log.error("Error deleting all alerts", e);
    }
  }

  public List<GridAlert> getUnresolved() {
    List<GridAlert> alerts = new ArrayList<>();
    String sql ="""
          SELECT ga.alert_id, ga.zone_id, z.zone_name, ga.alert_type,
              ga.load_at_alert, ga.severity, ga.created_ts, ga.resolved_ts
          FROM grid_alerts ga
          JOIN zones z ON ga.zone_id = z.zone_id
          WHERE ga.resolved_ts IS NULL
          ORDER BY FIELD(ga.severity, 'CRITICAL','HIGH','MEDIUM','LOW'), ga.created_ts DESC
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        alerts.add(mapRow(rs));
      }
    } catch (SQLException e) {
      log.error("Error fetching unresolved alerts", e);
    }
    return alerts;
  }

  public List<GridAlert> getRecent(int limit) {
    List<GridAlert> alerts = new ArrayList<>();
    String sql ="""
          SELECT ga.alert_id, ga.zone_id, z.zone_name, ga.alert_type,
              ga.load_at_alert, ga.severity, ga.created_ts, ga.resolved_ts
          FROM grid_alerts ga
          JOIN zones z ON ga.zone_id = z.zone_id
          ORDER BY ga.created_ts DESC
          LIMIT ?
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, limit);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          alerts.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching recent alerts", e);
    }
    return alerts;
  }

  public void resolveAlert(long alertId) {
    String sql ="UPDATE grid_alerts SET resolved_ts = NOW() WHERE alert_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setLong(1, alertId);
      ps.executeUpdate();
    } catch (SQLException e) {
      log.error("Error resolving alert {}", alertId, e);
    }
  }

  public void resolveByZoneAndType(int zoneId, String alertType) {
    String sql ="UPDATE grid_alerts SET resolved_ts = NOW() WHERE zone_id = ? AND alert_type = ? AND resolved_ts IS NULL";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      ps.setString(2, alertType);
      ps.executeUpdate();
    } catch (SQLException e) {
      log.error("Error resolving alerts for zone {} type {}", zoneId, alertType, e);
    }
  }

  public boolean hasUnresolvedAlert(int zoneId, String alertType) {
    String sql ="SELECT COUNT(*) FROM grid_alerts WHERE zone_id = ? AND alert_type = ? AND resolved_ts IS NULL";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      ps.setString(2, alertType);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next())
          return rs.getInt(1) > 0;
      }
    } catch (SQLException e) {
      log.error("Error checking unresolved alert", e);
    }
    return false;
  }

  /**
   * Count consecutive windows where zone was above threshold (for sustained high
   * detection).
   */
  public int getConsecutiveHighWindows(int zoneId, double thresholdFraction) {
    String sql ="""
          SELECT COUNT(*) as cnt
          FROM zone_load_summary zls
          JOIN zones z ON zls.zone_id = z.zone_id
          WHERE zls.zone_id = ?
           AND zls.total_load_kw >= (z.rated_capacity_kw * ?)
           AND zls.window_end >= DATE_SUB(NOW(), INTERVAL 1 HOUR)
          ORDER BY zls.window_end DESC
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      ps.setDouble(2, thresholdFraction);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next())
          return rs.getInt("cnt");
      }
    } catch (SQLException e) {
      log.error("Error checking consecutive high windows for zone {}", zoneId, e);
    }
    return 0;
  }

  private GridAlert mapRow(ResultSet rs) throws SQLException {
    GridAlert a = new GridAlert();
    a.setAlertId(rs.getLong("alert_id"));
    a.setZoneId(rs.getInt("zone_id"));
    a.setZoneName(rs.getString("zone_name"));
    a.setAlertType(rs.getString("alert_type"));
    a.setLoadAtAlert(rs.getDouble("load_at_alert"));
    a.setSeverity(rs.getString("severity"));
    a.setCreatedTs(rs.getTimestamp("created_ts").toLocalDateTime());
    Timestamp resolved = rs.getTimestamp("resolved_ts");
    a.setResolvedTs(resolved != null ? resolved.toLocalDateTime() : null);
    return a;
  }
}
