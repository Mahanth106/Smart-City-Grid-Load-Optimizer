package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents a load transfer plan between two zones.
 */
public class LoadTransferPlan {
  private long planId;
  private int fromZone;
  private int toZone;
  private double transferKw;
  private LocalDateTime recommendedTs;
  private String status;
  private Integer actionedBy;
  private LocalDateTime actionTs;
  private String notes;

  // Transient
  private String fromZoneName;
  private String toZoneName;
  private String operatorName;

  public LoadTransferPlan() {}

  public LoadTransferPlan(int fromZone, int toZone, double transferKw) {
    this.fromZone = fromZone;
    this.toZone = toZone;
    this.transferKw = transferKw;
    this.recommendedTs = LocalDateTime.now();
    this.status ="PENDING";
  }

  public long getPlanId() { return planId; }
  public void setPlanId(long planId) { this.planId = planId; }

  public int getFromZone() { return fromZone; }
  public void setFromZone(int fromZone) { this.fromZone = fromZone; }

  public int getToZone() { return toZone; }
  public void setToZone(int toZone) { this.toZone = toZone; }

  public double getTransferKw() { return transferKw; }
  public void setTransferKw(double transferKw) { this.transferKw = transferKw; }

  public LocalDateTime getRecommendedTs() { return recommendedTs; }
  public void setRecommendedTs(LocalDateTime recommendedTs) { this.recommendedTs = recommendedTs; }

  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }

  public Integer getActionedBy() { return actionedBy; }
  public void setActionedBy(Integer actionedBy) { this.actionedBy = actionedBy; }

  public LocalDateTime getActionTs() { return actionTs; }
  public void setActionTs(LocalDateTime actionTs) { this.actionTs = actionTs; }

  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }

  public String getFromZoneName() { return fromZoneName; }
  public void setFromZoneName(String fromZoneName) { this.fromZoneName = fromZoneName; }

  public String getToZoneName() { return toZoneName; }
  public void setToZoneName(String toZoneName) { this.toZoneName = toZoneName; }

  public String getOperatorName() { return operatorName; }
  public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
}
