package com.smartcity.grid.util;

import java.util.List;

/**
 * Simple linear regression for peak demand forecasting.
 * Uses least squares method computed in pure Java.
 */
public class LinearRegression {
  private double slope;
  private double intercept;
  private double rSquared;
  private boolean fitted = false;

  /**
   * Fit the model to data points.
   * @param xValues Independent variable (e.g., epoch timestamps)
   * @param yValues Dependent variable (e.g., peak load kW)
   */
  public void fit(double[] xValues, double[] yValues) {
    if (xValues.length != yValues.length || xValues.length < 2) {
      throw new IllegalArgumentException("Need at least 2 data points of equal length");
    }

    int n = xValues.length;
    double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0, sumY2 = 0;

    for (int i = 0; i < n; i++) {
      sumX += xValues[i];
      sumY += yValues[i];
      sumXY += xValues[i] * yValues[i];
      sumX2 += xValues[i] * xValues[i];
      sumY2 += yValues[i] * yValues[i];
    }

    double denominator = n * sumX2 - sumX * sumX;
    if (Math.abs(denominator) < 1e-10) {
      slope = 0;
      intercept = sumY / n;
    } else {
      slope = (n * sumXY - sumX * sumY) / denominator;
      intercept = (sumY - slope * sumX) / n;
    }

    // R-squared
    double meanY = sumY / n;
    double ssTotal = 0, ssResidual = 0;
    for (int i = 0; i < n; i++) {
      double predicted = slope * xValues[i] + intercept;
      ssTotal += (yValues[i] - meanY) * (yValues[i] - meanY);
      ssResidual += (yValues[i] - predicted) * (yValues[i] - predicted);
    }
    rSquared = ssTotal > 0 ? 1.0 - (ssResidual / ssTotal) : 0;
    fitted = true;
  }

  /**
   * Fit from parallel lists for convenience.
   */
  public void fit(List<Double> xValues, List<Double> yValues) {
    double[] x = xValues.stream().mapToDouble(Double::doubleValue).toArray();
    double[] y = yValues.stream().mapToDouble(Double::doubleValue).toArray();
    fit(x, y);
  }

  /**
   * Predict y value for a given x.
   */
  public double predict(double x) {
    if (!fitted) throw new IllegalStateException("Model not fitted yet");
    return slope * x + intercept;
  }

  public double getSlope() { return slope; }
  public double getIntercept() { return intercept; }
  public double getRSquared() { return rSquared; }
  public boolean isFitted() { return fitted; }

  /**
   * Get trend description.
   */
  public String getTrendDescription() {
    if (!fitted) return"Not fitted";
    if (slope > 0.001) return"Increasing ↑";
    if (slope < -0.001) return"Decreasing ↓";
    return"Stable →";
  }
}
