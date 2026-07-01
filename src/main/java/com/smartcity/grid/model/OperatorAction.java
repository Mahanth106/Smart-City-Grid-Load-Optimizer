package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents an operator's audited action.
 */
public class OperatorAction {
  private long actionId;
  private int operatorId;
  private String actionType;
  private Long entityId;
  private String notes;
  private LocalDateTime actionTs;

  // Transient
  private String operatorName;

  public OperatorAction() {}

  public OperatorAction(int operatorId, String actionType, Long entityId, String notes) {
    this.operatorId = operatorId;
    this.actionType = actionType;
    this.entityId = entityId;
    this.notes = notes;
    this.actionTs = LocalDateTime.now();
  }

  public long getActionId() { return actionId; }
  public void setActionId(long actionId) { this.actionId = actionId; }

  public int getOperatorId() { return operatorId; }
  public void setOperatorId(int operatorId) { this.operatorId = operatorId; }

  public String getActionType() { return actionType; }
  public void setActionType(String actionType) { this.actionType = actionType; }

  public Long getEntityId() { return entityId; }
  public void setEntityId(Long entityId) { this.entityId = entityId; }

  public String getNotes() { return notes; }
  public void setNotes(String notes) { this.notes = notes; }

  public LocalDateTime getActionTs() { return actionTs; }
  public void setActionTs(LocalDateTime actionTs) { this.actionTs = actionTs; }

  public String getOperatorName() { return operatorName; }
  public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
}
