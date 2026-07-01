package com.smartcity.grid.util;

import java.awt.Color;

/**
 * Provides color gradient mapping from load percentage.
 * Green (low load) → Amber (medium) → Red (overloaded)
 */
public class ColorGradient {

  // Predefined severity colors
  public static final Color GREEN = new Color(46, 204, 113);
  public static final Color YELLOW = new Color(241, 196, 15);
  public static final Color AMBER = new Color(243, 156, 18);
  public static final Color ORANGE = new Color(230, 126, 34);
  public static final Color RED = new Color(231, 76, 60);
  public static final Color DARK_RED = new Color(192, 57, 43);

  // Semi-transparent versions for fills
  public static final int FILL_ALPHA = 180;

  /**
   * Get a color representing the load percentage of a zone.
   * @param loadPercentage 0.0 to 1.0+ (can exceed 1.0 for overload)
   * @return Color from green to red
   */
  public static Color getLoadColor(double loadPercentage) {
    if (loadPercentage <= 0) return GREEN;

    float hue;
    float saturation = 0.8f;
    float brightness = 0.9f;

    if (loadPercentage <= 0.5) {
      // Green zone: 0-50%
      hue = 0.33f; // Pure green
    } else if (loadPercentage <= 0.7) {
      // Green → Yellow: 50-70%
      float t = (float) ((loadPercentage - 0.5) / 0.2);
      hue = 0.33f - (t * 0.18f); // Green (0.33) → Yellow-green (0.15)
    } else if (loadPercentage <= 0.85) {
      // Yellow → Amber: 70-85%
      float t = (float) ((loadPercentage - 0.7) / 0.15);
      hue = 0.15f - (t * 0.07f); // Yellow-green → Amber (0.08)
    } else if (loadPercentage <= 1.0) {
      // Amber → Red: 85-100%
      float t = (float) ((loadPercentage - 0.85) / 0.15);
      hue = 0.08f - (t * 0.08f); // Amber → Red (0.0)
      saturation = 0.85f + (t * 0.15f);
    } else {
      // Overload: pulsing deep red
      hue = 0.0f;
      saturation = 1.0f;
      brightness = 0.85f;
    }

    return Color.getHSBColor(hue, saturation, brightness);
  }

  /**
   * Get fill color with transparency.
   */
  public static Color getLoadFillColor(double loadPercentage) {
    Color base = getLoadColor(loadPercentage);
    return new Color(base.getRed(), base.getGreen(), base.getBlue(), FILL_ALPHA);
  }

  /**
   * Get severity color for alerts.
   */
  public static Color getSeverityColor(String severity) {
    return switch (severity) {
      case"CRITICAL"-> DARK_RED;
      case"HIGH"-> RED;
      case"MEDIUM"-> ORANGE;
      case"LOW"-> YELLOW;
      default -> GREEN;
    };
  }

  /**
   * Get contrasting text color for a background.
   */
  public static Color getTextColor(Color background) {
    double luminance = (0.299 * background.getRed() +
              0.587 * background.getGreen() +
              0.114 * background.getBlue()) / 255.0;
    return luminance > 0.5 ? Color.BLACK : Color.WHITE;
  }
}
