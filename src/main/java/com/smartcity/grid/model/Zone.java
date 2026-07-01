package com.smartcity.grid.model;

import java.util.List;

/**
 * Represents a distribution zone in the grid.
 */
public class Zone {
  private int zoneId;
  private String zoneName;
  private double ratedCapacityKw;
  private int substationId;
  private String geometryJson;

  // Transient fields (not stored in DB)
  private double currentLoadKw;
  private List<double[]> polygon;
  private double[] labelOffset;

  public Zone() {}

  public Zone(int zoneId, String zoneName, double ratedCapacityKw,
        int substationId, String geometryJson) {
    this.zoneId = zoneId;
    this.zoneName = zoneName;
    this.ratedCapacityKw = ratedCapacityKw;
    this.substationId = substationId;
    this.geometryJson = geometryJson;
  }

  public double getLoadPercentage() {
    if (ratedCapacityKw <= 0) return 0;
    return currentLoadKw / ratedCapacityKw;
  }

  // Getters and Setters
  public int getZoneId() { return zoneId; }
  public void setZoneId(int zoneId) { this.zoneId = zoneId; }

  public String getZoneName() { return zoneName; }
  public void setZoneName(String zoneName) { this.zoneName = zoneName; }

  public double getRatedCapacityKw() { return ratedCapacityKw; }
  public void setRatedCapacityKw(double ratedCapacityKw) { this.ratedCapacityKw = ratedCapacityKw; }

  public int getSubstationId() { return substationId; }
  public void setSubstationId(int substationId) { this.substationId = substationId; }

  public String getGeometryJson() { return geometryJson; }
  public void setGeometryJson(String geometryJson) { this.geometryJson = geometryJson; }

  public double getCurrentLoadKw() { return currentLoadKw; }
  public void setCurrentLoadKw(double currentLoadKw) { this.currentLoadKw = currentLoadKw; }

  public List<double[]> getPolygon() { return polygon; }
  public void setPolygon(List<double[]> polygon) { this.polygon = polygon; }

  public double[] getLabelOffset() { return labelOffset; }
  public void setLabelOffset(double[] labelOffset) { this.labelOffset = labelOffset; }

  @Override
  public String toString() {
    return zoneName +"("+ String.format("%.0f", currentLoadKw) +"/"+
        String.format("%.0f", ratedCapacityKw) +"kW)";
  }
}
