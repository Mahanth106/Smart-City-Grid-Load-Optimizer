package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.LoadTransferPlan;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for load_transfer_plans table.
 */
public class LoadTransferPlanDAO {
  private static final Logger log = LoggerFactory.getLogger(LoadTransferPlanDAO.class);

  public long createPlan(LoadTransferPlan plan) {
    String sql ="""
      INSERT INTO load_transfer_plans (from_zone, to_zone, transfer_kw, recommended_ts, status)
      VALUES (?, ?, ?, ?, ?)
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

      ps.setInt(1, plan.getFromZone());
      ps.setInt(2, plan.getToZone());
      ps.setDouble(3, plan.getTransferKw());
      ps.setTimestamp(4, Timestamp.valueOf(
          plan.getRecommendedTs() != null ? plan.getRecommendedTs() : LocalDateTime.now()));
      ps.setString(5, plan.getStatus() != null ? plan.getStatus() :"PENDING");
      ps.executeUpdate();

      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          long id = keys.getLong(1);
          plan.setPlanId(id);
          return id;
        }
      }
    } catch (SQLException e) {
      log.error("Error creating load transfer plan", e);
    }
    return -1;
  }

  public void updateStatus(long planId, String status, int operatorId, String notes) {
    String sql ="""
      UPDATE load_transfer_plans
      SET status = ?, actioned_by = ?, action_ts = NOW(), notes = ?
      WHERE plan_id = ?
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setString(1, status);
      ps.setInt(2, operatorId);
      ps.setString(3, notes);
      ps.setLong(4, planId);
      ps.executeUpdate();
      
      if ("ACCEPTED".equalsIgnoreCase(status)) {
         String offsetSql = "UPDATE zones z JOIN load_transfer_plans p ON z.zone_id = p.from_zone SET z.active_offset_kw = z.active_offset_kw - p.transfer_kw WHERE p.plan_id = ?";
         try (PreparedStatement ps2 = conn.prepareStatement(offsetSql)) { ps2.setLong(1, planId); ps2.executeUpdate(); }
         String offsetSql2 = "UPDATE zones z JOIN load_transfer_plans p ON z.zone_id = p.to_zone SET z.active_offset_kw = z.active_offset_kw + p.transfer_kw WHERE p.plan_id = ?";
         try (PreparedStatement ps3 = conn.prepareStatement(offsetSql2)) { ps3.setLong(1, planId); ps3.executeUpdate(); }
      }
    } catch (SQLException e) {
      log.error("Error updating plan {} status to {}", planId, status, e);
    }
  }

  public List<LoadTransferPlan> findPending() {
    return findByStatus("PENDING");
  }

  public List<LoadTransferPlan> findByStatus(String status) {
    List<LoadTransferPlan> plans = new ArrayList<>();
    String sql ="""
      SELECT ltp.plan_id, ltp.from_zone, ltp.to_zone, ltp.transfer_kw,
          ltp.recommended_ts, ltp.status, ltp.actioned_by, ltp.action_ts, ltp.notes,
          z1.zone_name as from_zone_name, z2.zone_name as to_zone_name,
          o.name as operator_name
      FROM load_transfer_plans ltp
      JOIN zones z1 ON ltp.from_zone = z1.zone_id
      JOIN zones z2 ON ltp.to_zone = z2.zone_id
      LEFT JOIN operators o ON ltp.actioned_by = o.operator_id
      WHERE ltp.status = ?
      ORDER BY ltp.recommended_ts DESC
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setString(1, status);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          plans.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching plans with status {}", status, e);
    }
    return plans;
  }

  public List<LoadTransferPlan> findRecent(int limit) {
    List<LoadTransferPlan> plans = new ArrayList<>();
    String sql ="""
      SELECT ltp.plan_id, ltp.from_zone, ltp.to_zone, ltp.transfer_kw,
          ltp.recommended_ts, ltp.status, ltp.actioned_by, ltp.action_ts, ltp.notes,
          z1.zone_name as from_zone_name, z2.zone_name as to_zone_name,
          o.name as operator_name
      FROM load_transfer_plans ltp
      JOIN zones z1 ON ltp.from_zone = z1.zone_id
      JOIN zones z2 ON ltp.to_zone = z2.zone_id
      LEFT JOIN operators o ON ltp.actioned_by = o.operator_id
      ORDER BY ltp.recommended_ts DESC
      LIMIT ?
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, limit);
      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          plans.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching recent plans", e);
    }
    return plans;
  }

  /**
   * Expire old pending plans.
   */
  public int expireOldPlans(int minutesOld) {
    String sql ="""
      UPDATE load_transfer_plans
      SET status = 'EXPIRED'
      WHERE status = 'PENDING'
       AND recommended_ts < DATE_SUB(NOW(), INTERVAL ? MINUTE)
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, minutesOld);
      return ps.executeUpdate();
    } catch (SQLException e) {
      log.error("Error expiring old plans", e);
    }
    return 0;
  }

  private LoadTransferPlan mapRow(ResultSet rs) throws SQLException {
    LoadTransferPlan p = new LoadTransferPlan();
    p.setPlanId(rs.getLong("plan_id"));
    p.setFromZone(rs.getInt("from_zone"));
    p.setToZone(rs.getInt("to_zone"));
    p.setTransferKw(rs.getDouble("transfer_kw"));
    p.setRecommendedTs(rs.getTimestamp("recommended_ts").toLocalDateTime());
    p.setStatus(rs.getString("status"));

    int actionedBy = rs.getInt("actioned_by");
    p.setActionedBy(rs.wasNull() ? null : actionedBy);

    Timestamp actionTs = rs.getTimestamp("action_ts");
    p.setActionTs(actionTs != null ? actionTs.toLocalDateTime() : null);

    p.setNotes(rs.getString("notes"));
    p.setFromZoneName(rs.getString("from_zone_name"));
    p.setToZoneName(rs.getString("to_zone_name"));
    p.setOperatorName(rs.getString("operator_name"));
    return p;
  }
}
