package com.smartcity.grid.ui;

import com.smartcity.grid.service.WeatherService;

import javax.swing.*;
import java.awt.*;

/**
 * Weather data overlay panel showing current conditions and their impact on load.
 */
public class WeatherOverlayPanel extends JPanel {
  private final WeatherService weatherService;
  private Timer refreshTimer;

  public WeatherOverlayPanel(WeatherService weatherService) {
    this.weatherService = weatherService;
    setBackground(new Color(25, 29, 38));
    setPreferredSize(new Dimension(200, 160));
    setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
  }

  public void startRefresh() {
    refreshTimer = new Timer(30000, e -> repaint());
    refreshTimer.start();
  }

  public void stopRefresh() {
    if (refreshTimer != null) refreshTimer.stop();
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2d = (Graphics2D) g;
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

    // Card background (translucent)
    g2d.setColor(new Color(25, 30, 40, 200));
    g2d.fillRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 16, 16);
    // Subtle glassy border
    g2d.setColor(new Color(255, 255, 255, 40));
    g2d.setStroke(new BasicStroke(1.2f));
    g2d.drawRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 16, 16);

    g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
    g2d.setColor(new Color(220, 225, 235));
    g2d.drawString("Weather Conditions", 15, 28);

    WeatherService.WeatherData data = weatherService.getLatestData();

    if (data == null) {
      g2d.setFont(new Font("Segoe UI", Font.ITALIC, 11));
      g2d.setColor(new Color(120, 135, 155));
      g2d.drawString("Fetching weather data...", 15, 55);
      return;
    }

    int y = 48;
    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    g2d.setColor(new Color(180, 190, 205));

    drawWeatherRow(g2d,"Temperature:", String.format("%.1f°C", data.temperatureC), y);
    y += 20;
    drawWeatherRow(g2d,"Humidity:", String.format("%.0f%%", data.humidityPct), y);
    y += 20;
    drawWeatherRow(g2d,"Wind:", String.format("%.1f km/h", data.windSpeedKmh), y);
    y += 20;
    drawWeatherRow(g2d,"Clouds:", String.format("%.0f%%", data.cloudCoverPct), y);
    y += 20;

    // Load impact
    double multiplier = weatherService.getTemperatureLoadMultiplier();
    Color impactColor = multiplier > 1.0 ? new Color(231, 76, 60) : new Color(46, 204, 113);
    g2d.setColor(impactColor);
    g2d.setFont(new Font("Segoe UI", Font.BOLD, 11));
    String impact = multiplier > 1.0 ?
        String.format("Load impact: +%.0f%%", (multiplier - 1) * 100) :
       "No load impact";
    g2d.drawString(impact, 15, y);
  }

  private void drawWeatherRow(Graphics2D g2d, String label, String value, int y) {
    g2d.drawString(label, 15, y);
    g2d.drawString(value, 130, y);
  }
}
