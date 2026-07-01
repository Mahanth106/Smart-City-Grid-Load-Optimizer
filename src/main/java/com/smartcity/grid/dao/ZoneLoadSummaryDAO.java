package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.ZoneLoadSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for zone_load_summary table.
 */
public class ZoneLoadSummaryDAO {
  private static final Logger log = LoggerFactory.getLogger(ZoneLoadSummaryDAO.class);

  /**
   * Call the stored procedure to aggregate zone load.
   */
  public void aggregateWindow(int windowMinutes) {
    String sql ="{CALL sp_aggregate_zone_load(?)}";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        CallableStatement cs = conn.prepareCall(sql)) {

      cs.setInt(1, windowMinutes);
      cs.execute();
      log.debug("Aggregation completed for {}-minute window", windowMinutes);
    } catch (SQLException e) {
      log.warn("Stored procedure failed, falling back to direct SQL", e);
      aggregateWindowDirect(windowMinutes);
    }
  }

  /**
   * Fallback: direct SQL aggregation if stored procedure fails.
   */
  private void aggregateWindowDirect(int windowMinutes) {
    String sql ="""
          INSERT INTO zone_load_summary (zone_id, window_start, window_end,
                          total_load_kw, peak_load_kw, avg_load_kw)
          SELECT
            m.zone_id,
            DATE_SUB(NOW(), INTERVAL ? MINUTE),
            NOW(),
            SUM(mr.reading_kw),
            MAX(mr.reading_kw),
            AVG(mr.reading_kw)
          FROM meter_readings mr
          JOIN meters m ON mr.meter_id = m.meter_id
          WHERE mr.recorded_ts BETWEEN DATE_SUB(NOW(), INTERVAL ? MINUTE) AND NOW()
          GROUP BY m.zone_id
          ON DUPLICATE KEY UPDATE
            total_load_kw = VALUES(total_load_kw),
            peak_load_kw = VALUES(peak_load_kw),
            avg_load_kw  = VALUES(avg_load_kw)
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, windowMinutes);
      ps.setInt(2, windowMinutes);
      ps.executeUpdate();
      log.debug("Direct SQL aggregation completed");
    } catch (SQLException e) {
      log.error("Direct SQL aggregation also failed", e);
    }
  }

  /**
   * Get the latest summary for each zone.
   */
  public List<ZoneLoadSummary> getLatestSummaries() {
    List<ZoneLoadSummary> summaries = new ArrayList<>();
    String sql ="""
          SELECT zls.summary_id, zls.zone_id, z.zone_name,
              zls.window_start, zls.window_end,
              zls.total_load_kw, zls.peak_load_kw, zls.avg_load_kw
          FROM zone_load_summary zls
          JOIN zones z ON zls.zone_id = z.zone_id
          INNER JOIN (
            SELECT zone_id, MAX(window_end) as max_end
            FROM zone_load_summary GROUP BY zone_id
          ) latest ON zls.zone_id = latest.zone_id AND zls.window_end = latest.max_end
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        summaries.add(mapRow(rs));
      }
    } catch (SQLException e) {
      log.error("Error fetching latest summaries", e);
    }
    return summaries;
  }

  /**
   * Get summaries for a zone within a time range (for analytics).
   */
  public List<ZoneLoadSummary> findByZoneAndTimeRange(int zoneId,
      LocalDateTime from,
      LocalDateTime to) {
    List<ZoneLoadSummary> summaries = new ArrayList<>();
    String sql ="""
          SELECT zls.summary_id, zls.zone_id, z.zone_name,
              zls.window_start, zls.window_end,
              zls.total_load_kw, zls.peak_load_kw, zls.avg_load_kw,
              (zls.total_load_kw - 
               COALESCE((SELECT SUM(transfer_kw) FROM load_transfer_plans WHERE from_zone = zls.zone_id AND status = 'ACCEPTED' AND action_ts <= zls.window_end), 0) +
               COALESCE((SELECT SUM(transfer_kw) FROM load_transfer_plans WHERE to_zone = zls.zone_id AND status = 'ACCEPTED' AND action_ts <= zls.window_end), 0)) as effective_load_kw
          FROM zone_load_summary zls
          JOIN zones z ON zls.zone_id = z.zone_id
          WHERE zls.zone_id = ? AND zls.window_start >= ? AND zls.window_end <= ?
          ORDER BY zls.window_start
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      ps.setTimestamp(2, Timestamp.valueOf(from));
      ps.setTimestamp(3, Timestamp.valueOf(to));

      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          summaries.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching summaries for zone {}", zoneId, e);
    }
    return summaries;
  }

  /**
   * Get all summaries for analytics (all zones, time range).
   */
  public List<ZoneLoadSummary> findByTimeRange(LocalDateTime from, LocalDateTime to) {
    List<ZoneLoadSummary> summaries = new ArrayList<>();
    String sql ="""
          SELECT zls.summary_id, zls.zone_id, z.zone_name,
              zls.window_start, zls.window_end,
              zls.total_load_kw, zls.peak_load_kw, zls.avg_load_kw,
              (zls.total_load_kw - 
               COALESCE((SELECT SUM(transfer_kw) FROM load_transfer_plans WHERE from_zone = zls.zone_id AND status = 'ACCEPTED' AND action_ts <= zls.window_end), 0) +
               COALESCE((SELECT SUM(transfer_kw) FROM load_transfer_plans WHERE to_zone = zls.zone_id AND status = 'ACCEPTED' AND action_ts <= zls.window_end), 0)) as effective_load_kw
          FROM zone_load_summary zls
          JOIN zones z ON zls.zone_id = z.zone_id
          WHERE zls.window_start >= ? AND zls.window_end <= ?
          ORDER BY zls.zone_id, zls.window_start
       """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
        PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setTimestamp(1, Timestamp.valueOf(from));
      ps.setTimestamp(2, Timestamp.valueOf(to));

      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          summaries.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching summaries by time range", e);
    }
    return summaries;
  }

  private ZoneLoadSummary mapRow(ResultSet rs) throws SQLException {
    ZoneLoadSummary s = new ZoneLoadSummary();
    s.setSummaryId(rs.getLong("summary_id"));
    s.setZoneId(rs.getInt("zone_id"));
    s.setZoneName(rs.getString("zone_name"));
    s.setWindowStart(rs.getTimestamp("window_start").toLocalDateTime());
    s.setWindowEnd(rs.getTimestamp("window_end").toLocalDateTime());
    
    // Check for effective_load_kw column (added for analytics)
    double totalLoad;
    try {
        totalLoad = rs.getDouble("effective_load_kw");
    } catch (SQLException e) {
        totalLoad = rs.getDouble("total_load_kw");
    }

    s.setTotalLoadKw(totalLoad);
    s.setPeakLoadKw(rs.getDouble("peak_load_kw"));
    s.setAvgLoadKw(rs.getDouble("avg_load_kw"));
    return s;
  }
}
