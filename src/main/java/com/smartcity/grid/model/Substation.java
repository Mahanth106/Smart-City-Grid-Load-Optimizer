package com.smartcity.grid.model;

/**
 * Represents an electrical substation.
 */
public class Substation {
  private int substationId;
  private String name;
  private double maxLoadKw;
  private String location;

  public Substation() {}

  public Substation(int substationId, String name, double maxLoadKw, String location) {
    this.substationId = substationId;
    this.name = name;
    this.maxLoadKw = maxLoadKw;
    this.location = location;
  }

  public int getSubstationId() { return substationId; }
  public void setSubstationId(int substationId) { this.substationId = substationId; }

  public String getName() { return name; }
  public void setName(String name) { this.name = name; }

  public double getMaxLoadKw() { return maxLoadKw; }
  public void setMaxLoadKw(double maxLoadKw) { this.maxLoadKw = maxLoadKw; }

  public String getLocation() { return location; }
  public void setLocation(String location) { this.location = location; }

  @Override
  public String toString() { return name +"("+ location +")"; }
}
