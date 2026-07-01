package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.MeterReading;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Data Access Object for meter_readings table.
 * Optimized for high-volume batch inserts.
 */
public class MeterReadingDAO {
  private static final Logger log = LoggerFactory.getLogger(MeterReadingDAO.class);

  /**
   * Batch insert meter readings with configurable batch size.
   * Uses auto-commit OFF for performance.
   */
  public int batchInsert(List<MeterReading> readings, int batchSize) {
    String sql ="INSERT INTO meter_readings (meter_id, reading_kw, recorded_ts) VALUES (?, ?, ?)";
    int totalInserted = 0;

    try (Connection conn = DatabaseConfig.getInstance().getConnection()) {
      conn.setAutoCommit(false);

      try (PreparedStatement ps = conn.prepareStatement(sql)) {
        int count = 0;

        for (MeterReading r : readings) {
          ps.setInt(1, r.getMeterId());
          ps.setDouble(2, r.getReadingKw());
          ps.setTimestamp(3, Timestamp.valueOf(r.getRecordedTs()));
          ps.addBatch();
          count++;

          if (count % batchSize == 0) {
            int[] results = ps.executeBatch();
            totalInserted += results.length;
            conn.commit();
          }
        }

        // Execute remaining
        if (count % batchSize != 0) {
          int[] results = ps.executeBatch();
          totalInserted += results.length;
          conn.commit();
        }

        log.debug("Batch inserted {} meter readings", totalInserted);
      } catch (SQLException e) {
        conn.rollback();
        log.error("Batch insert failed, rolled back", e);
        throw e;
      } finally {
        conn.setAutoCommit(true);
      }
    } catch (SQLException e) {
      log.error("Error in batch insert of meter readings", e);
    }
    return totalInserted;
  }

  /**
   * Get latest reading for each meter in a zone.
   */
  public double getZoneCurrentLoad(int zoneId) {
    String sql ="""
      SELECT COALESCE(SUM(latest.reading_kw), 0) as total_load
      FROM (
        SELECT mr.reading_kw
        FROM meter_readings mr
        INNER JOIN meters m ON mr.meter_id = m.meter_id
        WHERE m.zone_id = ?
         AND mr.recorded_ts = (
           SELECT MAX(mr2.recorded_ts)
           FROM meter_readings mr2
           WHERE mr2.meter_id = mr.meter_id
         )
      ) latest
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          return rs.getDouble("total_load");
        }
      }
    } catch (SQLException e) {
      log.error("Error getting zone {} current load", zoneId, e);
    }
    return 0;
  }

  /**
   * Get readings for a meter within a time range.
   */
  public List<MeterReading> findByMeterAndTimeRange(int meterId,
                            LocalDateTime from,
                            LocalDateTime to) {
    List<MeterReading> readings = new java.util.ArrayList<>();
    String sql ="""
      SELECT reading_id, meter_id, reading_kw, recorded_ts
      FROM meter_readings
      WHERE meter_id = ? AND recorded_ts BETWEEN ? AND ?
      ORDER BY recorded_ts
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, meterId);
      ps.setTimestamp(2, Timestamp.valueOf(from));
      ps.setTimestamp(3, Timestamp.valueOf(to));

      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          MeterReading r = new MeterReading();
          r.setReadingId(rs.getLong("reading_id"));
          r.setMeterId(rs.getInt("meter_id"));
          r.setReadingKw(rs.getDouble("reading_kw"));
          r.setRecordedTs(rs.getTimestamp("recorded_ts").toLocalDateTime());
          readings.add(r);
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching readings for meter {}", meterId, e);
    }
    return readings;
  }

  /**
   * Get total reading count (for stats).
   */
  public long getTotalCount() {
    String sql ="SELECT COUNT(*) FROM meter_readings";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      if (rs.next()) return rs.getLong(1);
    } catch (SQLException e) {
      log.error("Error counting readings", e);
    }
    return 0;
  }
}
