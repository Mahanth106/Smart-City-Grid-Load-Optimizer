package com.smartcity.grid.model;

/**
 * Represents a smart meter.
 */
public class Meter {
  private int meterId;
  private int zoneId;
  private String consumerType;
  private double ratedLoadKw;

  public Meter() {}

  public Meter(int meterId, int zoneId, String consumerType, double ratedLoadKw) {
    this.meterId = meterId;
    this.zoneId = zoneId;
    this.consumerType = consumerType;
    this.ratedLoadKw = ratedLoadKw;
  }

  public int getMeterId() { return meterId; }
  public void setMeterId(int meterId) { this.meterId = meterId; }

  public int getZoneId() { return zoneId; }
  public void setZoneId(int zoneId) { this.zoneId = zoneId; }

  public String getConsumerType() { return consumerType; }
  public void setConsumerType(String consumerType) { this.consumerType = consumerType; }

  public double getRatedLoadKw() { return ratedLoadKw; }
  public void setRatedLoadKw(double ratedLoadKw) { this.ratedLoadKw = ratedLoadKw; }
}
