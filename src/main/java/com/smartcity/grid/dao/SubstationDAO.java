package com.smartcity.grid.dao;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.model.Substation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for substations table.
 */
public class SubstationDAO {
  private static final Logger log = LoggerFactory.getLogger(SubstationDAO.class);

  public List<Substation> findAll() {
    List<Substation> list = new ArrayList<>();
    String sql ="SELECT substation_id, name, max_load_kw, location FROM substations";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        Substation s = new Substation();
        s.setSubstationId(rs.getInt("substation_id"));
        s.setName(rs.getString("name"));
        s.setMaxLoadKw(rs.getDouble("max_load_kw"));
        s.setLocation(rs.getString("location"));
        list.add(s);
      }
    } catch (SQLException e) {
      log.error("Error fetching substations", e);
    }
    return list;
  }

  public Substation findById(int substationId) {
    String sql ="SELECT substation_id, name, max_load_kw, location FROM substations WHERE substation_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, substationId);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) {
          Substation s = new Substation();
          s.setSubstationId(rs.getInt("substation_id"));
          s.setName(rs.getString("name"));
          s.setMaxLoadKw(rs.getDouble("max_load_kw"));
          s.setLocation(rs.getString("location"));
          return s;
        }
      }
    } catch (SQLException e) {
      log.error("Error fetching substation {}", substationId, e);
    }
    return null;
  }
}
