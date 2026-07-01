package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents a single smart meter reading.
 */
public class MeterReading {
  private long readingId;
  private int meterId;
  private double readingKw;
  private LocalDateTime recordedTs;

  public MeterReading() {}

  public MeterReading(int meterId, double readingKw, LocalDateTime recordedTs) {
    this.meterId = meterId;
    this.readingKw = readingKw;
    this.recordedTs = recordedTs;
  }

  public long getReadingId() { return readingId; }
  public void setReadingId(long readingId) { this.readingId = readingId; }

  public int getMeterId() { return meterId; }
  public void setMeterId(int meterId) { this.meterId = meterId; }

  public double getReadingKw() { return readingKw; }
  public void setReadingKw(double readingKw) { this.readingKw = readingKw; }

  public LocalDateTime getRecordedTs() { return recordedTs; }
  public void setRecordedTs(LocalDateTime recordedTs) { this.recordedTs = recordedTs; }
}
