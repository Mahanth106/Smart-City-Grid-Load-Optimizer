package com.smartcity.grid.service;

import com.smartcity.grid.dao.ZoneLoadSummaryDAO;
import com.smartcity.grid.model.ZoneLoadSummary;
import com.smartcity.grid.util.LinearRegression;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Forecast service using linear regression for peak demand prediction.
 */
public class ForecastService {
  private static final Logger log = LoggerFactory.getLogger(ForecastService.class);

  private final ZoneLoadSummaryDAO summaryDAO = new ZoneLoadSummaryDAO();

  /**
   * Forecast peak load for a zone for the next N hours.
   */
  public Map<String, Object> forecastZone(int zoneId, int hoursAhead) {
    LocalDateTime now = LocalDateTime.now();
    LocalDateTime from = now.minusHours(24); // Use last 24 hours of data

    List<ZoneLoadSummary> summaries = summaryDAO.findByZoneAndTimeRange(zoneId, from, now);

    Map<String, Object> result = new HashMap<>();
    result.put("zoneId", zoneId);
    result.put("hoursAhead", hoursAhead);

    if (summaries.size() < 3) {
      result.put("error","Insufficient data points for forecast");
      return result;
    }

    // Prepare data for regression
    List<Double> xValues = new ArrayList<>();
    List<Double> yValues = new ArrayList<>();

    for (ZoneLoadSummary s : summaries) {
      double x = s.getWindowEnd().toEpochSecond(ZoneOffset.UTC);
      xValues.add(x);
      yValues.add(s.getPeakLoadKw());
    }

    // Fit linear regression
    LinearRegression regression = new LinearRegression();
    try {
      regression.fit(xValues, yValues);
    } catch (Exception e) {
      result.put("error","Regression failed:"+ e.getMessage());
      return result;
    }

    // Predict future peak
    double futureEpoch = now.plusHours(hoursAhead).toEpochSecond(ZoneOffset.UTC);
    double predictedPeak = regression.predict(futureEpoch);

    result.put("predictedPeakKw", Math.round(predictedPeak * 100.0) / 100.0);
    result.put("rSquared", Math.round(regression.getRSquared() * 1000.0) / 1000.0);
    result.put("trend", regression.getTrendDescription());
    result.put("slope", regression.getSlope());
    result.put("dataPoints", summaries.size());

    // Generate prediction series (hourly)
    List<double[]> predictions = new ArrayList<>();
    for (int h = 0; h <= hoursAhead; h++) {
      double epoch = now.plusHours(h).toEpochSecond(ZoneOffset.UTC);
      double pred = regression.predict(epoch);
      predictions.add(new double[]{epoch, Math.max(0, pred)});
    }
    result.put("predictions", predictions);

    return result;
  }

  /**
   * Get historical data formatted for JFreeChart.
   */
  public List<double[]> getHistoricalPeaks(int zoneId, int hoursBack) {
    LocalDateTime from = LocalDateTime.now().minusHours(hoursBack);
    List<ZoneLoadSummary> summaries = summaryDAO.findByZoneAndTimeRange(
        zoneId, from, LocalDateTime.now());

    return summaries.stream()
        .map(s -> new double[]{
          s.getWindowEnd().toEpochSecond(ZoneOffset.UTC) * 1000, // millis for JFreeChart
          s.getPeakLoadKw()
        })
        .collect(Collectors.toList());
  }

  /**
   * Get load curve data (total load over time) for a zone.
   */
  public List<double[]> getLoadCurve(int zoneId, int hoursBack) {
    LocalDateTime from = LocalDateTime.now().minusHours(hoursBack);
    List<ZoneLoadSummary> summaries = summaryDAO.findByZoneAndTimeRange(
        zoneId, from, LocalDateTime.now());

    return summaries.stream()
        .map(s -> new double[]{
          s.getWindowEnd().toEpochSecond(ZoneOffset.UTC) * 1000,
          s.getTotalLoadKw()
        })
        .collect(Collectors.toList());
  }
}
