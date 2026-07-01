package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.Meter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for meters table.
 */
public class MeterDAO {
  private static final Logger log = LoggerFactory.getLogger(MeterDAO.class);

  public List<Meter> findAll() {
    List<Meter> meters = new ArrayList<>();
    String sql ="SELECT meter_id, zone_id, consumer_type, rated_load_kw FROM meters";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        meters.add(mapRow(rs));
      }
    } catch (SQLException e) {
      log.error("Error fetching all meters", e);
    }
    return meters;
  }

  public List<Meter> findByZone(int zoneId) {
    List<Meter> meters = new ArrayList<>();
    String sql ="SELECT meter_id, zone_id, consumer_type, rated_load_kw FROM meters WHERE zone_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          meters.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching meters for zone {}", zoneId, e);
    }
    return meters;
  }

  public List<Integer> findAllMeterIds() {
    List<Integer> ids = new ArrayList<>();
    String sql ="SELECT meter_id FROM meters ORDER BY meter_id";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        ids.add(rs.getInt("meter_id"));
      }
    } catch (SQLException e) {
      log.error("Error fetching meter IDs", e);
    }
    return ids;
  }

  public int getCountByZone(int zoneId) {
    String sql ="SELECT COUNT(*) FROM meters WHERE zone_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) return rs.getInt(1);
      }
    } catch (SQLException e) {
      log.error("Error counting meters for zone {}", zoneId, e);
    }
    return 0;
  }

  private Meter mapRow(ResultSet rs) throws SQLException {
    Meter m = new Meter();
    m.setMeterId(rs.getInt("meter_id"));
    m.setZoneId(rs.getInt("zone_id"));
    m.setConsumerType(rs.getString("consumer_type"));
    m.setRatedLoadKw(rs.getDouble("rated_load_kw"));
    return m;
  }
}
