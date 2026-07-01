package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.Operator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for operators table.
 */
public class OperatorDAO {
  private static final Logger log = LoggerFactory.getLogger(OperatorDAO.class);

  public Operator findByName(String name) {
    String sql ="""
      SELECT operator_id, name, role, password_hash, email, created_ts
      FROM operators WHERE name = ?
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setString(1, name);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) return mapRow(rs);
      }
    } catch (SQLException e) {
      log.error("Error finding operator by name {}", name, e);
    }
    return null;
  }

  public Operator findById(int operatorId) {
    String sql ="""
      SELECT operator_id, name, role, password_hash, email, created_ts
      FROM operators WHERE operator_id = ?
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, operatorId);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) return mapRow(rs);
      }
    } catch (SQLException e) {
      log.error("Error finding operator {}", operatorId, e);
    }
    return null;
  }

  public List<Operator> findAll() {
    List<Operator> list = new ArrayList<>();
    String sql ="SELECT operator_id, name, role, password_hash, email, created_ts FROM operators";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        list.add(mapRow(rs));
      }
    } catch (SQLException e) {
      log.error("Error fetching all operators", e);
    }
    return list;
  }

  public int create(Operator op) {
    String sql ="INSERT INTO operators (name, role, password_hash, email) VALUES (?, ?, ?, ?)";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

      ps.setString(1, op.getName());
      ps.setString(2, op.getRole());
      ps.setString(3, op.getPasswordHash());
      ps.setString(4, op.getEmail());
      ps.executeUpdate();

      try (ResultSet keys = ps.getGeneratedKeys()) {
        if (keys.next()) {
          int id = keys.getInt(1);
          op.setOperatorId(id);
          return id;
        }
      }
    } catch (SQLException e) {
      log.error("Error creating operator", e);
    }
    return -1;
  }

  private Operator mapRow(ResultSet rs) throws SQLException {
    Operator o = new Operator();
    o.setOperatorId(rs.getInt("operator_id"));
    o.setName(rs.getString("name"));
    o.setRole(rs.getString("role"));
    o.setPasswordHash(rs.getString("password_hash"));
    o.setEmail(rs.getString("email"));
    Timestamp ts = rs.getTimestamp("created_ts");
    o.setCreatedTs(ts != null ? ts.toLocalDateTime() : null);
    return o;
  }
}
