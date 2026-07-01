package com.smartcity.grid.util;

/**
 * Application-wide constants.
 */
public final class Constants {
  private Constants() {
  }

  // Application
  public static final String APP_NAME ="Smart City Grid Load Optimizer";
  public static final String APP_VERSION ="1.0";

  // Simulator defaults
  public static final int DEFAULT_THREAD_COUNT = 4;
  public static final int DEFAULT_BATCH_SIZE = 500;
  public static final int DEFAULT_METER_COUNT = 10000;
  public static final int DEFAULT_SIM_INTERVAL_SEC = 15;

  // Aggregation
  public static final int DEFAULT_WINDOW_MINUTES = 15;
  public static final int DEFAULT_AGG_INTERVAL_SEC = 10;

  // Anomaly thresholds (as fraction of rated capacity)
  public static final double THRESHOLD_OVERLOAD = 1.0;
  public static final double THRESHOLD_NEAR_OVERLOAD = 0.90;
  public static final double THRESHOLD_SUSTAINED_HIGH = 0.85;
  public static final double THRESHOLD_ANOMALY_SPIKE = 0.50;
  public static final double THRESHOLD_VOLTAGE_SAG = 0.20;
  public static final int SUSTAINED_HIGH_WINDOWS = 3;

  // Load shedding
  public static final double SHEDDING_TARGET_FRACTION = 0.85;
  public static final int PLAN_EXPIRY_MINUTES = 15;

  // Alert severity levels
  public static final String SEVERITY_LOW ="LOW";
  public static final String SEVERITY_MEDIUM ="MEDIUM";
  public static final String SEVERITY_HIGH ="HIGH";
  public static final String SEVERITY_CRITICAL ="CRITICAL";

  // Alert types
  public static final String ALERT_OVERLOAD ="OVERLOAD";
  public static final String ALERT_NEAR_OVERLOAD ="NEAR_OVERLOAD";
  public static final String ALERT_TRANSFORMER_OVERHEAT ="TRANSFORMER_OVERHEAT";
  public static final String ALERT_ANOMALY ="ANOMALY";
  public static final String ALERT_VOLTAGE_SAG ="VOLTAGE_SAG";

  // Plan statuses
  public static final String STATUS_PENDING ="PENDING";
  public static final String STATUS_ACCEPTED ="ACCEPTED";
  public static final String STATUS_REJECTED ="REJECTED";
  public static final String STATUS_EXPIRED ="EXPIRED";

  // Operator roles
  public static final String ROLE_ADMIN ="ADMIN";
  public static final String ROLE_OPERATOR ="OPERATOR";
  public static final String ROLE_VIEWER ="VIEWER";

  // Action types
  public static final String ACTION_LOGIN ="LOGIN";
  public static final String ACTION_LOGOUT ="LOGOUT";
  public static final String ACTION_PLAN_ACCEPTED ="PLAN_ACCEPTED";
  public static final String ACTION_PLAN_REJECTED ="PLAN_REJECTED";
  public static final String ACTION_PLAN_DEFERRED ="PLAN_DEFERRED";
  public static final String ACTION_ALERT_ACK ="ALERT_ACKNOWLEDGED";
  public static final String ACTION_ALERT_RESOLVED ="ALERT_RESOLVED";
  public static final String ACTION_SIM_STARTED ="SIMULATOR_STARTED";
  public static final String ACTION_SIM_STOPPED ="SIMULATOR_STOPPED";

  // UI refresh intervals (milliseconds)
  public static final int TOPOLOGY_REFRESH_MS = 2000;
  public static final int ALERT_REFRESH_MS = 3000;
  public static final int STATUS_REFRESH_MS = 5000;

  // Consumer types
  public static final String CONSUMER_RESIDENTIAL ="RESIDENTIAL";
  public static final String CONSUMER_COMMERCIAL ="COMMERCIAL";
  public static final String CONSUMER_INDUSTRIAL ="INDUSTRIAL";

  // Consumer load ranges (kW)
  public static final double RESIDENTIAL_BASE_MIN = 0.3;
  public static final double RESIDENTIAL_BASE_MAX = 3.0;
  public static final double COMMERCIAL_BASE_MIN = 5.0;
  public static final double COMMERCIAL_BASE_MAX = 50.0;
  public static final double INDUSTRIAL_BASE_MIN = 50.0;
  public static final double INDUSTRIAL_BASE_MAX = 500.0;
}
