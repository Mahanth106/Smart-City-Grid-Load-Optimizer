package com.smartcity.grid.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartcity.grid.config.DatabaseConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.*;

/**
 * Weather service that fetches data from Open-Meteo API (free, no key needed).
 */
public class WeatherService {
  private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

  private final HttpClient httpClient;
  private final Gson gson = new Gson();
  private ScheduledExecutorService scheduler;
  private String apiUrl;
  private double latitude;
  private double longitude;
  private int pollMinutes;
  private WeatherData latestData;

  public WeatherService() {
    DatabaseConfig config = DatabaseConfig.getInstance();
    this.apiUrl = config.getProperty("weather.api.url",
       "https://api.open-meteo.com/v1/forecast");
    this.latitude = Double.parseDouble(config.getProperty("weather.latitude","12.97"));
    this.longitude = Double.parseDouble(config.getProperty("weather.longitude","77.59"));
    this.pollMinutes = config.getIntProperty("weather.poll.minutes", 15);

    this.httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();
  }

  public void start() {
    scheduler = Executors.newSingleThreadScheduledExecutor();
    scheduler.scheduleAtFixedRate(() -> {
      try {
        fetchWeather();
      } catch (Exception e) {
        log.error("Weather fetch error", e);
      }
    }, 0, pollMinutes, TimeUnit.MINUTES);

    log.info("Weather service started — polling every {} minutes", pollMinutes);
  }

  public void stop() {
    if (scheduler != null) {
      scheduler.shutdown();
    }
  }

  public void fetchWeather() {
    try {
      String url = String.format(
         "%s?latitude=%.2f&longitude=%.2f"+
         "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,cloud_cover"+
         "&hourly=temperature_2m,direct_radiation",
          apiUrl, latitude, longitude
      );

      HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(url))
          .timeout(Duration.ofSeconds(15))
          .GET()
          .build();

      HttpResponse<String> response = httpClient.send(request,
          HttpResponse.BodyHandlers.ofString());

      if (response.statusCode() == 200) {
        parseAndStore(response.body());
      } else {
        log.warn("Weather API returned status {}", response.statusCode());
      }
    } catch (Exception e) {
      log.error("Failed to fetch weather data", e);
    }
  }

  private void parseAndStore(String json) {
    try {
      JsonObject root = gson.fromJson(json, JsonObject.class);
      JsonObject current = root.getAsJsonObject("current");

      if (current != null) {
        WeatherData data = new WeatherData();
        data.temperatureC = current.has("temperature_2m") ?
            current.get("temperature_2m").getAsDouble() : 0;
        data.humidityPct = current.has("relative_humidity_2m") ?
            current.get("relative_humidity_2m").getAsDouble() : 0;
        data.windSpeedKmh = current.has("wind_speed_10m") ?
            current.get("wind_speed_10m").getAsDouble() : 0;
        data.cloudCoverPct = current.has("cloud_cover") ?
            current.get("cloud_cover").getAsDouble() : 0;

        // Get solar irradiance from hourly data (current hour)
        JsonObject hourly = root.getAsJsonObject("hourly");
        if (hourly != null && hourly.has("direct_radiation")) {
          JsonArray radiation = hourly.getAsJsonArray("direct_radiation");
          int currentHour = LocalDateTime.now().getHour();
          if (currentHour < radiation.size()) {
            data.solarIrradiance = radiation.get(currentHour).getAsDouble();
          }
        }

        data.recordedTs = LocalDateTime.now();
        latestData = data;

        // Store in DB
        storeWeatherData(data);
        log.info("Weather updated: {}°C, {}% humidity, {} km/h wind, {}% clouds",
            data.temperatureC, data.humidityPct, data.windSpeedKmh, data.cloudCoverPct);
      }
    } catch (Exception e) {
      log.error("Failed to parse weather data", e);
    }
  }

  private void storeWeatherData(WeatherData data) {
    String sql ="""
      INSERT INTO weather_data (location, temperature_c, humidity_pct,
                    wind_speed_kmh, cloud_cover_pct, solar_irradiance, recorded_ts)
      VALUES (?, ?, ?, ?, ?, ?, ?)
   """;

    try (Connection conn = DatabaseConfig.getInstance().getConnection();
       PreparedStatement ps = conn.prepareStatement(sql)) {

      ps.setString(1, String.format("%.2f,%.2f", latitude, longitude));
      ps.setDouble(2, data.temperatureC);
      ps.setDouble(3, data.humidityPct);
      ps.setDouble(4, data.windSpeedKmh);
      ps.setDouble(5, data.cloudCoverPct);
      ps.setDouble(6, data.solarIrradiance);
      ps.setTimestamp(7, Timestamp.valueOf(data.recordedTs));
      ps.executeUpdate();
    } catch (SQLException e) {
      log.error("Failed to store weather data", e);
    }
  }

  /**
   * Get load adjustment multiplier based on temperature.
   * High temperature → higher AC load → higher multiplier.
   */
  public double getTemperatureLoadMultiplier() {
    if (latestData == null) return 1.0;

    double temp = latestData.temperatureC;
    if (temp > 35) return 1.20;    // Very hot: +20%
    if (temp > 30) return 1.10;    // Hot: +10%
    if (temp < 5) return 1.15;    // Very cold: +15% (heating)
    if (temp < 10) return 1.05;    // Cold: +5%
    return 1.0;            // Comfortable: no adjustment
  }

  public WeatherData getLatestData() { return latestData; }

  /**
   * Weather data record.
   */
  public static class WeatherData {
    public double temperatureC;
    public double humidityPct;
    public double windSpeedKmh;
    public double cloudCoverPct;
    public double solarIrradiance;
    public LocalDateTime recordedTs;
  }
}
