package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents aggregated load data for a zone within a time window.
 */
public class ZoneLoadSummary {
  private long summaryId;
  private int zoneId;
  private LocalDateTime windowStart;
  private LocalDateTime windowEnd;
  private double totalLoadKw;
  private double peakLoadKw;
  private double avgLoadKw;

  // Transient
  private String zoneName;

  public ZoneLoadSummary() {}

  public long getSummaryId() { return summaryId; }
  public void setSummaryId(long summaryId) { this.summaryId = summaryId; }

  public int getZoneId() { return zoneId; }
  public void setZoneId(int zoneId) { this.zoneId = zoneId; }

  public LocalDateTime getWindowStart() { return windowStart; }
  public void setWindowStart(LocalDateTime windowStart) { this.windowStart = windowStart; }

  public LocalDateTime getWindowEnd() { return windowEnd; }
  public void setWindowEnd(LocalDateTime windowEnd) { this.windowEnd = windowEnd; }

  public double getTotalLoadKw() { return totalLoadKw; }
  public void setTotalLoadKw(double totalLoadKw) { this.totalLoadKw = totalLoadKw; }

  public double getPeakLoadKw() { return peakLoadKw; }
  public void setPeakLoadKw(double peakLoadKw) { this.peakLoadKw = peakLoadKw; }

  public double getAvgLoadKw() { return avgLoadKw; }
  public void setAvgLoadKw(double avgLoadKw) { this.avgLoadKw = avgLoadKw; }

  public String getZoneName() { return zoneName; }
  public void setZoneName(String zoneName) { this.zoneName = zoneName; }
}
