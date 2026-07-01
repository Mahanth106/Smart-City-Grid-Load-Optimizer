package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents a grid alert triggered by anomaly detection.
 */
public class GridAlert {
  private long alertId;
  private int zoneId;
  private String alertType;
  private double loadAtAlert;
  private String severity;
  private LocalDateTime createdTs;
  private LocalDateTime resolvedTs;

  // Transient
  private String zoneName;

  public GridAlert() {
  }

  public GridAlert(int zoneId, String alertType, double loadAtAlert,
      String severity) {
    this.zoneId = zoneId;
    this.alertType = alertType;
    this.loadAtAlert = loadAtAlert;
    this.severity = severity;
    this.createdTs = LocalDateTime.now();
  }

  public boolean isResolved() {
    return resolvedTs != null;
  }

  public long getAlertId() {
    return alertId;
  }

  public void setAlertId(long alertId) {
    this.alertId = alertId;
  }

  public int getZoneId() {
    return zoneId;
  }

  public void setZoneId(int zoneId) {
    this.zoneId = zoneId;
  }

  public String getAlertType() {
    return alertType;
  }

  public void setAlertType(String alertType) {
    this.alertType = alertType;
  }

  public double getLoadAtAlert() {
    return loadAtAlert;
  }

  public void setLoadAtAlert(double loadAtAlert) {
    this.loadAtAlert = loadAtAlert;
  }

  public String getSeverity() {
    return severity;
  }

  public void setSeverity(String severity) {
    this.severity = severity;
  }

  public LocalDateTime getCreatedTs() {
    return createdTs;
  }

  public void setCreatedTs(LocalDateTime createdTs) {
    this.createdTs = createdTs;
  }

  public LocalDateTime getResolvedTs() {
    return resolvedTs;
  }

  public void setResolvedTs(LocalDateTime resolvedTs) {
    this.resolvedTs = resolvedTs;
  }

  public String getZoneName() {
    return zoneName;
  }

  public void setZoneName(String zoneName) {
    this.zoneName = zoneName;
  }
}
