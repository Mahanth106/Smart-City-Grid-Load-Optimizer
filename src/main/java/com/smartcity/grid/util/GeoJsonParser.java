package com.smartcity.grid.util;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses geometry JSON from the zones table into polygon coordinates.
 */
public class GeoJsonParser {
  private static final Gson gson = new Gson();

  /**
   * Parse geometry JSON string into polygon point list.
   * Expected format: {"polygon":[[x1,y1],[x2,y2],...],"label_offset":[x,y]}
   */
  public static List<double[]> parsePolygon(String geometryJson) {
    List<double[]> points = new ArrayList<>();
    if (geometryJson == null || geometryJson.isEmpty()) return points;

    try {
      JsonObject obj = gson.fromJson(geometryJson, JsonObject.class);
      JsonArray polygon = obj.getAsJsonArray("polygon");

      if (polygon != null) {
        for (int i = 0; i < polygon.size(); i++) {
          JsonArray point = polygon.get(i).getAsJsonArray();
          double x = point.get(0).getAsDouble();
          double y = point.get(1).getAsDouble();
          points.add(new double[]{x, y});
        }
      }
    } catch (Exception e) {
      // Return empty polygon on parse failure
    }
    return points;
  }

  /**
   * Parse label offset from geometry JSON.
   */
  public static double[] parseLabelOffset(String geometryJson) {
    if (geometryJson == null || geometryJson.isEmpty()) return new double[]{0, 0};

    try {
      JsonObject obj = gson.fromJson(geometryJson, JsonObject.class);
      JsonArray offset = obj.getAsJsonArray("label_offset");

      if (offset != null && offset.size() == 2) {
        return new double[]{
          offset.get(0).getAsDouble(),
          offset.get(1).getAsDouble()
        };
      }
    } catch (Exception e) {
      // Return default
    }

    // Fallback: compute centroid from polygon
    List<double[]> polygon = parsePolygon(geometryJson);
    if (!polygon.isEmpty()) {
      double cx = 0, cy = 0;
      for (double[] p : polygon) { cx += p[0]; cy += p[1]; }
      return new double[]{cx / polygon.size(), cy / polygon.size()};
    }
    return new double[]{0, 0};
  }

  /**
   * Compute centroid of polygon.
   */
  public static double[] computeCentroid(List<double[]> polygon) {
    if (polygon == null || polygon.isEmpty()) return new double[]{0, 0};
    double cx = 0, cy = 0;
    for (double[] p : polygon) { cx += p[0]; cy += p[1]; }
    return new double[]{cx / polygon.size(), cy / polygon.size()};
  }
}
