package com.smartcity.grid.model;

import java.time.LocalDateTime;

/**
 * Represents a system operator.
 */
public class Operator {
  private int operatorId;
  private String name;
  private String role;
  private String passwordHash;
  private String email;
  private LocalDateTime createdTs;

  public Operator() {}

  public Operator(int operatorId, String name, String role) {
    this.operatorId = operatorId;
    this.name = name;
    this.role = role;
  }

  public boolean isAdmin() { return"ADMIN".equals(role); }
  public boolean canAction() { return"ADMIN".equals(role) ||"OPERATOR".equals(role); }

  public int getOperatorId() { return operatorId; }
  public void setOperatorId(int operatorId) { this.operatorId = operatorId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public String getRole() { return role; }
  public void setRole(String role) { this.role = role; }

  public String getPasswordHash() { return passwordHash; }
  public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }

  public LocalDateTime getCreatedTs() { return createdTs; }
  public void setCreatedTs(LocalDateTime createdTs) { this.createdTs = createdTs; }

  @Override
  public String toString() { return name +"["+ role +"]"; }
}
