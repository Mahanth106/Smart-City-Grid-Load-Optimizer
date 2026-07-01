package com.smartcity.grid.service;

import com.smartcity.grid.dao.GridAlertDAO;
import com.smartcity.grid.dao.ZoneDAO;
import com.smartcity.grid.dao.ZoneLoadSummaryDAO;
import com.smartcity.grid.model.GridAlert;
import com.smartcity.grid.model.Zone;
import com.smartcity.grid.model.ZoneLoadSummary;
import com.smartcity.grid.util.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Rule engine that compares zone load against rated capacity.
 * Detects overloads, near-overloads, anomalies, and voltage sags.
 */
public class AnomalyDetectionService {
  private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionService.class);

  private final ZoneDAO zoneDAO = new ZoneDAO();
  private final GridAlertDAO alertDAO = new GridAlertDAO();
  private final ZoneLoadSummaryDAO summaryDAO = new ZoneLoadSummaryDAO();
  private Consumer<List<GridAlert>> alertCallback;

  /**
   * Run anomaly detection across all zones.
   * Should be called after each aggregation cycle.
   */
  public List<GridAlert> detectAnomalies() {
    List<GridAlert> newAlerts = new ArrayList<>();

    // Fetches effective load including load transfers
    List<Zone> zones = zoneDAO.findAllWithSummaryLoad();
    List<ZoneLoadSummary> summaries = summaryDAO.getLatestSummaries();

    for (Zone zone : zones) {
      ZoneLoadSummary summary = summaries.stream()
          .filter(s -> s.getZoneId() == zone.getZoneId())
          .findFirst()
          .orElse(null);

      if (summary == null || zone.getCurrentLoadKw() <= 0) continue;

      double loadFraction = zone.getCurrentLoadKw() / zone.getRatedCapacityKw();
      double currentLoad = zone.getCurrentLoadKw();

      // Rule 1: OVERLOAD — load ≥ 100% rated capacity
      if (loadFraction >= Constants.THRESHOLD_OVERLOAD) {
        GridAlert alert = checkAndCreateAlert(zone, Constants.ALERT_OVERLOAD,
            currentLoad, Constants.SEVERITY_CRITICAL);
        if (alert != null) newAlerts.add(alert);
      } else {
        // Auto-resolve overload if load dropped
        alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_OVERLOAD);
      }

      // Rule 2: NEAR_OVERLOAD — load ≥ 90% rated capacity
      if (loadFraction >= Constants.THRESHOLD_NEAR_OVERLOAD && loadFraction < Constants.THRESHOLD_OVERLOAD) {
        GridAlert alert = checkAndCreateAlert(zone, Constants.ALERT_NEAR_OVERLOAD,
            currentLoad, Constants.SEVERITY_HIGH);
        if (alert != null) newAlerts.add(alert);
      } else if (loadFraction < Constants.THRESHOLD_NEAR_OVERLOAD) {
        alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_NEAR_OVERLOAD);
      }

      // Rule 3: TRANSFORMER_OVERHEAT — sustained high load (≥85% for 3+ windows)
      if (loadFraction >= Constants.THRESHOLD_SUSTAINED_HIGH) {
        int consecutiveWindows = alertDAO.getConsecutiveHighWindows(
            zone.getZoneId(), Constants.THRESHOLD_SUSTAINED_HIGH);
        if (consecutiveWindows >= Constants.SUSTAINED_HIGH_WINDOWS) {
          GridAlert alert = checkAndCreateAlert(zone, Constants.ALERT_TRANSFORMER_OVERHEAT,
              currentLoad, Constants.SEVERITY_HIGH);
          if (alert != null) newAlerts.add(alert);
        }
      } else {
        alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_TRANSFORMER_OVERHEAT);
      }

      // Rule 4: ANOMALY — sudden spike > 50% in one window
      // Compare with previous summary to detect spikes
      // (Simplified: if peak >> avg, flag anomaly)
      if (summary.getPeakLoadKw() > 0 && summary.getAvgLoadKw() > 0) {
        double spikeRatio = summary.getPeakLoadKw() / summary.getAvgLoadKw();
        if (spikeRatio > (1 + Constants.THRESHOLD_ANOMALY_SPIKE)) {
          GridAlert alert = checkAndCreateAlert(zone, Constants.ALERT_ANOMALY,
              summary.getPeakLoadKw(), Constants.SEVERITY_MEDIUM);
          if (alert != null) newAlerts.add(alert);
        } else {
          alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_ANOMALY);
        }
      } else {
        alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_ANOMALY);
      }

      // Rule 5: VOLTAGE_SAG — load < 20% (possible outage)
      if (loadFraction < Constants.THRESHOLD_VOLTAGE_SAG && loadFraction > 0) {
        GridAlert alert = checkAndCreateAlert(zone, Constants.ALERT_VOLTAGE_SAG,
            currentLoad, Constants.SEVERITY_MEDIUM);
        if (alert != null) newAlerts.add(alert);
      } else if (loadFraction >= Constants.THRESHOLD_VOLTAGE_SAG) {
        alertDAO.resolveByZoneAndType(zone.getZoneId(), Constants.ALERT_VOLTAGE_SAG);
      }
    }

    if (!newAlerts.isEmpty()) {
      log.info("Detected {} new anomalies", newAlerts.size());
      if (alertCallback != null) {
        alertCallback.accept(newAlerts);
      }
    }

    return newAlerts;
  }

  /**
   * Check for existing unresolved alert and create new one if needed.
   */
  private GridAlert checkAndCreateAlert(Zone zone, String alertType,
                      double loadAtAlert, String severity) {
    // Don't duplicate unresolved alerts of same type for same zone
    if (alertDAO.hasUnresolvedAlert(zone.getZoneId(), alertType)) {
      return null;
    }

    GridAlert alert = new GridAlert(zone.getZoneId(), alertType, loadAtAlert, severity);
    alert.setZoneName(zone.getZoneName());
    long id = alertDAO.insertAlert(alert);

    if (id > 0) {
      log.warn("ALERT [{}] Zone: {} | Type: {} | Load: {} kW | Severity: {}",
          id, zone.getZoneName(), alertType, String.format("%.1f", loadAtAlert), severity);
      return alert;
    }
    return null;
  }

  public void setAlertCallback(Consumer<List<GridAlert>> callback) {
    this.alertCallback = callback;
  }
}
