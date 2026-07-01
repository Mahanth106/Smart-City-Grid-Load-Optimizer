package com.smartcity.grid.service;

import com.smartcity.grid.config.DatabaseConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Service for simulating renewable energy output (solar/wind) based on weather data.
 */
public class RenewableEnergyService {
  private static final Logger log = LoggerFactory.getLogger(RenewableEnergyService.class);

  private final WeatherService weatherService;

  public RenewableEnergyService(WeatherService weatherService) {
    this.weatherService = weatherService;
  }

  /**
   * Update renewable energy output based on current weather conditions.
   */
  public void updateOutputs() {
    WeatherService.WeatherData weather = weatherService.getLatestData();
    if (weather == null) {
      log.debug("No weather data available, using defaults");
      return;
    }

    List<RenewableSource> sources = getAllSources();
    for (RenewableSource source : sources) {
      double output = calculateOutput(source, weather);
      updateSourceOutput(source.sourceId, output);
    }
  }

  /**
   * Calculate energy output based on source type and weather.
   */
  private double calculateOutput(RenewableSource source, WeatherService.WeatherData weather) {
    return switch (source.sourceType) {
      case"SOLAR"-> calculateSolarOutput(source, weather);
      case"WIND"-> calculateWindOutput(source, weather);
      default -> 0;
    };
  }

  /**
   * Solar output based on cloud cover and time of day.
   */
  private double calculateSolarOutput(RenewableSource source, WeatherService.WeatherData weather) {
    int hour = LocalDateTime.now().getHour();

    // Extended solar hours for demo visibility (6 AM - 9 PM)
    if (hour < 6 || hour > 21) return 0;

    // Time-of-day factor (peak at noon)
    double timeFactor = Math.sin((hour - 6) * Math.PI / 15);

    // Cloud cover factor (100% clouds → 15% output)
    double cloudFactor = 1.0 - (weather.cloudCoverPct / 100.0 * 0.85);

    // Irradiance factor
    double irradianceFactor = weather.solarIrradiance > 0 ?
        Math.min(1.0, weather.solarIrradiance / 800.0) : cloudFactor;

    double output = source.ratedCapacityKw * timeFactor * irradianceFactor;
    return Math.max(0, Math.round(output * 100.0) / 100.0);
  }

  /**
   * Wind output based on wind speed (simplified power curve).
   */
  private double calculateWindOutput(RenewableSource source, WeatherService.WeatherData weather) {
    double windSpeed = weather.windSpeedKmh;

    // Simplified wind power curve (relaxed for demo: starts at 5 km/h)
    if (windSpeed < 5) return 0;
    if (windSpeed > 90) return 0; // Safety cut-out

    double outputFraction;
    if (windSpeed <= 45) {
      // Cubic relationship up to rated speed
      outputFraction = Math.pow((windSpeed - 5) / 40.0, 3);
    } else {
      outputFraction = 1.0; // At rated power
    }

    double output = source.ratedCapacityKw * outputFraction;
    return Math.round(output * 100.0) / 100.0;
  }

  /**
   * Get total renewable output for a zone.
   */
  public double getZoneRenewableOutput(int zoneId) {
    String sql ="SELECT COALESCE(SUM(current_output_kw), 0) FROM renewable_sources WHERE zone_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setInt(1, zoneId);
      try (ResultSet rs = ps.executeQuery()) {
        if (rs.next()) return rs.getDouble(1);
      }
    } catch (SQLException e) {
      log.error("Error getting renewable output for zone {}", zoneId, e);
    }
    return 0;
  }

  private List<RenewableSource> getAllSources() {
    List<RenewableSource> sources = new ArrayList<>();
    String sql ="SELECT source_id, zone_id, source_type, rated_capacity_kw, current_output_kw FROM renewable_sources";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       Statement stmt = conn.createStatement();
       ResultSet rs = stmt.executeQuery(sql)) {

      while (rs.next()) {
        RenewableSource s = new RenewableSource();
        s.sourceId = rs.getInt("source_id");
        s.zoneId = rs.getInt("zone_id");
        s.sourceType = rs.getString("source_type");
        s.ratedCapacityKw = rs.getDouble("rated_capacity_kw");
        s.currentOutputKw = rs.getDouble("current_output_kw");
        sources.add(s);
      }
    } catch (SQLException e) {
      log.error("Error fetching renewable sources", e);
    }
    return sources;
  }

  private void updateSourceOutput(int sourceId, double outputKw) {
    String sql ="UPDATE renewable_sources SET current_output_kw = ?, last_updated = NOW() WHERE source_id = ?";

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setDouble(1, outputKw);
      ps.setInt(2, sourceId);
      ps.executeUpdate();
    } catch (SQLException e) {
      log.error("Error updating renewable source {} output", sourceId, e);
    }
  }

  public static class RenewableSource {
    public int sourceId;
    public int zoneId;
    public String sourceType;
    public double ratedCapacityKw;
    public double currentOutputKw;
  }
}
