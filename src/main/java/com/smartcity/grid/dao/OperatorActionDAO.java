package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.OperatorAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for operator_actions audit table.
 */
public class OperatorActionDAO {
  private static final Logger log = LoggerFactory.getLogger(OperatorActionDAO.class);

  public long logAction(OperatorAction action) {
    String sql ="""
      INSERT INTO operator_actions (operator_id, action_type, entity_id, notes, action_ts)
      VALUES (?, ?, ?, ?, ?)
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

      ps.setInt(1, action.getOperatorId());
      ps.setString(2, action.getActionType());
      if (action.getEntityId() != null) {
        ps.setLong(3, action.getEntityId());
      } else {
        ps.setNull(3, Types.BIGINT);
      }
      ps.setString(4, action.getNotes());
      ps.setTimestamp(5, Timestamp.valueOf(
          action.getActionTs() != null ? action.getActionTs() : LocalDateTime.now()));
      ps.executeUpdate();

      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          long id = keys.getLong(1);
          action.setActionId(id);
          return id;
        }
      }
    } catch (SQLException e) {
      log.error("Error logging operator action", e);
    }
    return -1;
  }

  public List<OperatorAction> findByOperator(int operatorId) {
    return findWithFilter("oa.operator_id ="+ operatorId, null, null, 100);
  }

  public List<OperatorAction> findByDateRange(LocalDateTime from, LocalDateTime to) {
    return findWithFilter(null, from, to, 500);
  }

  public List<OperatorAction> findRecent(int limit) {
    return findWithFilter(null, null, null, limit);
  }

  public List<OperatorAction> findAll(LocalDateTime from, LocalDateTime to,
                     Integer operatorId, String actionType, int limit) {
    List<OperatorAction> actions = new ArrayList<>();
    StringBuilder sql = new StringBuilder("""
      SELECT oa.action_id, oa.operator_id, o.name as operator_name,
          oa.action_type, oa.entity_id, oa.notes, oa.action_ts
      FROM operator_actions oa
      JOIN operators o ON oa.operator_id = o.operator_id
      WHERE 1=1
   """);

    List<Object> params = new ArrayList<>();
    if (from != null) {
      sql.append("AND oa.action_ts >= ?");
      params.add(Timestamp.valueOf(from));
    }
    if (to != null) {
      sql.append("AND oa.action_ts <= ?");
      params.add(Timestamp.valueOf(to));
    }
    if (operatorId != null) {
      sql.append("AND oa.operator_id = ?");
      params.add(operatorId);
    }
    if (actionType != null && !actionType.isEmpty()) {
      sql.append("AND oa.action_type = ?");
      params.add(actionType);
    }
    sql.append("ORDER BY oa.action_ts DESC LIMIT ?");
    params.add(limit);

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql.toString())) {

      for (int i = 0; i < params.size(); i++) {
        Object p = params.get(i);
        if (p instanceof Timestamp) ps.setTimestamp(i + 1, (Timestamp) p);
        else if (p instanceof Integer) ps.setInt(i + 1, (Integer) p);
        else if (p instanceof String) ps.setString(i + 1, (String) p);
      }

      try (ResultSet rs = ps.executeQuery()) {
        while (rs.next()) {
          actions.add(mapRow(rs));
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching operator actions", e);
    }
    return actions;
  }

  private List<OperatorAction> findWithFilter(String filter,
                         LocalDateTime from, LocalDateTime to,
                         int limit) {
    return findAll(from, to, null, null, limit);
  }

  private OperatorAction mapRow(ResultSet rs) throws SQLException {
    OperatorAction a = new OperatorAction();
    a.setActionId(rs.getLong("action_id"));
    a.setOperatorId(rs.getInt("operator_id"));
    a.setOperatorName(rs.getString("operator_name"));
    a.setActionType(rs.getString("action_type"));
    long entityId = rs.getLong("entity_id");
    a.setEntityId(rs.wasNull() ? null : entityId);
    a.setNotes(rs.getString("notes"));
    a.setActionTs(rs.getTimestamp("action_ts").toLocalDateTime());
    return a;
  }
}
