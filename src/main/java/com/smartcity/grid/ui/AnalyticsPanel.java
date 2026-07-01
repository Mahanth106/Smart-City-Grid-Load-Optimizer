package com.smartcity.grid.ui;

import com.smartcity.grid.dao.ZoneDAO;
import com.smartcity.grid.dao.ZoneLoadSummaryDAO;
import com.smartcity.grid.model.Zone;
import com.smartcity.grid.model.ZoneLoadSummary;
import com.smartcity.grid.service.ForecastService;
import com.smartcity.grid.util.ColorGradient;
import com.smartcity.grid.util.LinearRegression;

import org.jfree.chart.*;
import org.jfree.chart.axis.*;
import org.jfree.chart.plot.*;
import org.jfree.chart.renderer.xy.*;
import org.jfree.data.time.*;
import org.jfree.data.xy.*;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.plot.CategoryPlot;

import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.List;

/**
 * Analytics panel with JFreeChart time-series and forecasting.
 */
public class AnalyticsPanel extends JPanel {
  private final ZoneDAO zoneDAO = new ZoneDAO();
  private final ZoneLoadSummaryDAO summaryDAO = new ZoneLoadSummaryDAO();
  private final ForecastService forecastService = new ForecastService();
  private JTabbedPane tabbedPane;

  public AnalyticsPanel() {
    setLayout(new BorderLayout());
    setBackground(new Color(25, 29, 38));

    // Header
    JPanel headerPanel = new JPanel(new BorderLayout());
    headerPanel.setBackground(new Color(30, 35, 48));
    headerPanel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

    JLabel titleLabel = new JLabel("Historical Analytics & Forecasting");
    titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
    titleLabel.setForeground(new Color(220, 225, 235));
    headerPanel.add(titleLabel, BorderLayout.WEST);

    JButton refreshBtn = new JButton("Refresh");
    refreshBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    refreshBtn.setBackground(new Color(52, 152, 219));
    refreshBtn.setForeground(Color.WHITE);
    refreshBtn.setFocusPainted(false);
    refreshBtn.setBorderPainted(false);
    refreshBtn.addActionListener(e -> refreshCharts());
    headerPanel.add(refreshBtn, BorderLayout.EAST);

    add(headerPanel, BorderLayout.NORTH);

    // Tabbed charts
    tabbedPane = new JTabbedPane();
    tabbedPane.setBackground(new Color(30, 35, 48));
    tabbedPane.setForeground(new Color(200, 210, 220));
    tabbedPane.setFont(new Font("Segoe UI", Font.PLAIN, 12));

    tabbedPane.addTab("Load Curves", createPlaceholderPanel("Load curves will appear after data is generated"));
    tabbedPane.addTab("Peak Forecast", createPlaceholderPanel("Peak forecast will appear after sufficient data"));
    tabbedPane.addTab("Zone Comparison", createPlaceholderPanel("Zone comparison will appear after data is generated"));
    tabbedPane.addTab("Capacity Gauges", createPlaceholderPanel("Capacity gauges will appear when zones have data"));

    add(tabbedPane, BorderLayout.CENTER);
  }

  public void refreshCharts() {
    SwingWorker<Void, Void> worker = new SwingWorker<>() {
      @Override
      protected Void doInBackground() {
        return null;
      }

      @Override
      protected void done() {
        try {
          tabbedPane.setComponentAt(0, createLoadCurvesChart());
          tabbedPane.setComponentAt(1, createForecastChart());
          tabbedPane.setComponentAt(2, createZoneComparisonChart());
          tabbedPane.setComponentAt(3, createCapacityPanel());
        } catch (Exception e) {
          // Keep placeholder on error
        }
      }
    };
    worker.execute();
  }

  /**
   * Daily load curves per zone — time-series line chart.
   */
  private JPanel createLoadCurvesChart() {
    TimeSeriesCollection dataset = new TimeSeriesCollection();
    List<Zone> zones = zoneDAO.findAll();
    LocalDateTime from = LocalDateTime.now().minusMinutes(30);
    LocalDateTime to = LocalDateTime.now();

    Color[] colors = {
      new Color(52, 152, 219), new Color(46, 204, 113),
      new Color(241, 196, 15), new Color(231, 76, 60),
      new Color(155, 89, 182), new Color(230, 126, 34)
    };

    int colorIdx = 0;
    for (Zone zone : zones) {
      List<ZoneLoadSummary> data = summaryDAO.findByZoneAndTimeRange(
          zone.getZoneId(), from, to);

      if (!data.isEmpty()) {
        TimeSeries series = new TimeSeries(zone.getZoneName());
        for (ZoneLoadSummary s : data) {
          long millis = s.getWindowEnd().toInstant(ZoneOffset.UTC).toEpochMilli();
          series.addOrUpdate(new FixedMillisecond(millis), s.getTotalLoadKw());
        }
        dataset.addSeries(series);
      }
      colorIdx++;
    }

    JFreeChart chart = ChartFactory.createTimeSeriesChart(
       "Zone Load Curves (Last 30 Mins)","Time","Load (kW)",
        dataset, true, true, false);

    styleChart(chart);

    // Color the series
    XYPlot plot = chart.getXYPlot();
    for (int i = 0; i < Math.min(dataset.getSeriesCount(), colors.length); i++) {
      plot.getRenderer().setSeriesPaint(i, colors[i]);
      ((XYLineAndShapeRenderer) plot.getRenderer()).setSeriesStroke(
          i, new BasicStroke(2.0f));
    }

    ChartPanel chartPanel = new ChartPanel(chart);
    chartPanel.setBackground(new Color(25, 29, 38));
    return chartPanel;
  }

  /**
   * Peak demand forecast with linear regression trend line.
   */
  private JPanel createForecastChart() {
    XYSeriesCollection dataset = new XYSeriesCollection();
    List<Zone> zones = zoneDAO.findAll();

    if (zones.isEmpty()) return createPlaceholderPanel("No zones available");

    // Use first zone with data for demo
    Zone targetZone = zones.get(0);
    List<double[]> historicalPeaks = forecastService.getHistoricalPeaks(
        targetZone.getZoneId(), 12);

    if (historicalPeaks.size() < 3) {
      return createPlaceholderPanel("Need at least 3 data points for forecast. Let the simulator run longer.");
    }

    // Historical data series
    XYSeries historySeries = new XYSeries("Historical Peak");
    for (double[] point : historicalPeaks) {
      historySeries.add(point[0], point[1]);
    }
    dataset.addSeries(historySeries);

    // Regression line
    double[] xVals = historicalPeaks.stream().mapToDouble(p -> p[0]).toArray();
    double[] yVals = historicalPeaks.stream().mapToDouble(p -> p[1]).toArray();

    LinearRegression lr = new LinearRegression();
    try {
      lr.fit(xVals, yVals);

      XYSeries trendSeries = new XYSeries("Trend (R²="+
          String.format("%.3f", lr.getRSquared()) +")");

      double startX = xVals[0];
      double endX = xVals[xVals.length - 1] + 3600000; // +1 hour
      trendSeries.add(startX, lr.predict(startX));
      trendSeries.add(endX, lr.predict(endX));
      dataset.addSeries(trendSeries);
    } catch (Exception e) {
      // Skip trend line
    }

    JFreeChart chart = ChartFactory.createXYLineChart(
       "Peak Demand Forecast —"+ targetZone.getZoneName(),
       "Time","Peak Load (kW)", dataset,
        PlotOrientation.VERTICAL, true, true, false);

    styleChart(chart);

    XYPlot plot = chart.getXYPlot();
    DateAxis dateAxis = new DateAxis("Time");
    dateAxis.setDateFormatOverride(new SimpleDateFormat("HH:mm:ss"));
    plot.setDomainAxis(dateAxis);
    
    plot.getRenderer().setSeriesPaint(0, new Color(52, 152, 219));
    plot.getRenderer().setSeriesPaint(1, new Color(231, 76, 60));
    ((XYLineAndShapeRenderer) plot.getRenderer()).setSeriesShapesVisible(0, true);
    ((XYLineAndShapeRenderer) plot.getRenderer()).setSeriesStroke(
        1, new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                  10.0f, new float[]{10.0f}, 0.0f));

    ChartPanel chartPanel = new ChartPanel(chart);
    chartPanel.setBackground(new Color(25, 29, 38));
    return chartPanel;
  }

  /**
   * Zone comparison bar chart.
   */
  private JPanel createZoneComparisonChart() {
    List<Zone> zones = zoneDAO.findAllWithSummaryLoad();
    if (zones.isEmpty()) return createPlaceholderPanel("No zone data available");

    DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    for (Zone z : zones) {
      dataset.addValue(z.getCurrentLoadKw(), "Current Load", z.getZoneName());
      dataset.addValue(z.getRatedCapacityKw(), "Rated Capacity", z.getZoneName());
    }

    JFreeChart chart = ChartFactory.createLineChart(
       "Zone Load vs Capacity","Zone","kW", dataset,
        PlotOrientation.VERTICAL, true, true, false);

    styleChart(chart);

    CategoryPlot plot = chart.getCategoryPlot();
    LineAndShapeRenderer renderer = new LineAndShapeRenderer();
    renderer.setSeriesPaint(0, new Color(52, 152, 219));
    renderer.setSeriesPaint(1, new Color(149, 165, 186));
    renderer.setSeriesStroke(0, new BasicStroke(3.0f));
    renderer.setSeriesStroke(1, new BasicStroke(2.0f, BasicStroke.CAP_BUTT,
        BasicStroke.JOIN_MITER, 10.0f, new float[]{6.0f}, 0.0f));
    renderer.setSeriesShapesVisible(0, true);
    renderer.setSeriesShapesVisible(1, false);
    plot.setRenderer(renderer);

    ChartPanel chartPanel = new ChartPanel(chart);
    chartPanel.setBackground(new Color(25, 29, 38));
    return chartPanel;
  }

  /**
   * Capacity utilization display with custom gauge-like panels.
   */
  private JPanel createCapacityPanel() {
    List<Zone> zones = zoneDAO.findAllWithSummaryLoad();
    if (zones.isEmpty()) return createPlaceholderPanel("No zone data available");

    JPanel panel = new JPanel(new GridLayout(2, 3, 10, 10));
    panel.setBackground(new Color(25, 29, 38));
    panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

    for (Zone zone : zones) {
      panel.add(createGaugeCard(zone));
    }

    return panel;
  }

  private JPanel createGaugeCard(Zone zone) {
    JPanel card = new JPanel() {
      @Override
      protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        double pct = zone.getLoadPercentage();

        // Background card
        g2d.setColor(new Color(35, 40, 55));
        g2d.fillRoundRect(0, 0, w, h, 15, 15);

        // Zone name
        g2d.setColor(new Color(220, 225, 235));
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
        FontMetrics fm = g2d.getFontMetrics();
        g2d.drawString(zone.getZoneName(), (w - fm.stringWidth(zone.getZoneName())) / 2, 25);

        // Gauge arc
        int arcSize = Math.min(w, h) - 80;
        int arcX = (w - arcSize) / 2;
        int arcY = 35;

        // Background arc
        g2d.setStroke(new BasicStroke(12f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2d.setColor(new Color(50, 55, 70));
        g2d.drawArc(arcX, arcY, arcSize, arcSize, 200, -220);

        // Filled arc
        Color gaugeColor = ColorGradient.getLoadColor(pct);
        g2d.setColor(gaugeColor);
        int sweepAngle = (int) (-220 * Math.min(pct, 1.2));
        g2d.drawArc(arcX, arcY, arcSize, arcSize, 200, sweepAngle);

        // Percentage text
        g2d.setFont(new Font("Segoe UI", Font.BOLD, 24));
        String pctStr = String.format("%.0f%%", pct * 100);
        fm = g2d.getFontMetrics();
        g2d.setColor(gaugeColor);
        g2d.drawString(pctStr, (w - fm.stringWidth(pctStr)) / 2, arcY + arcSize / 2 + 15);

        // Load details
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        g2d.setColor(new Color(149, 165, 186));
        String loadStr = String.format("%.0f / %.0f kW", zone.getCurrentLoadKw(), zone.getRatedCapacityKw());
        fm = g2d.getFontMetrics();
        g2d.drawString(loadStr, (w - fm.stringWidth(loadStr)) / 2, h - 15);
      }
    };

    card.setPreferredSize(new Dimension(180, 180));
    card.setOpaque(false);
    return card;
  }

  private void styleChart(JFreeChart chart) {
    chart.setBackgroundPaint(new Color(25, 29, 38));
    chart.getTitle().setPaint(new Color(220, 225, 235));
    chart.getTitle().setFont(new Font("Segoe UI", Font.BOLD, 14));

    if (chart.getLegend() != null) {
      chart.getLegend().setBackgroundPaint(new Color(30, 35, 48));
      chart.getLegend().setItemPaint(new Color(180, 190, 200));
      chart.getLegend().setItemFont(new Font("Segoe UI", Font.PLAIN, 11));
    }

    Plot plot = chart.getPlot();
    plot.setBackgroundPaint(new Color(30, 35, 48));
    plot.setOutlinePaint(new Color(50, 60, 75));

    if (plot instanceof XYPlot xyPlot) {
      xyPlot.setDomainGridlinePaint(new Color(45, 55, 70));
      xyPlot.setRangeGridlinePaint(new Color(45, 55, 70));
      xyPlot.getDomainAxis().setTickLabelPaint(new Color(140, 155, 175));
      xyPlot.getDomainAxis().setLabelPaint(new Color(170, 180, 195));
      xyPlot.getRangeAxis().setTickLabelPaint(new Color(140, 155, 175));
      xyPlot.getRangeAxis().setLabelPaint(new Color(170, 180, 195));
    } else if (plot instanceof CategoryPlot catPlot) {
      catPlot.setDomainGridlinePaint(new Color(45, 55, 70));
      catPlot.setRangeGridlinePaint(new Color(45, 55, 70));
      catPlot.getDomainAxis().setTickLabelPaint(new Color(140, 155, 175));
      catPlot.getDomainAxis().setLabelPaint(new Color(170, 180, 195));
      catPlot.getRangeAxis().setTickLabelPaint(new Color(140, 155, 175));
      catPlot.getRangeAxis().setLabelPaint(new Color(170, 180, 195));
    }
  }

  private JPanel createPlaceholderPanel(String message) {
    JPanel panel = new JPanel(new GridBagLayout());
    panel.setBackground(new Color(25, 29, 38));
    JLabel label = new JLabel(message);
    label.setFont(new Font("Segoe UI", Font.ITALIC, 14));
    label.setForeground(new Color(120, 135, 155));
    panel.add(label);
    return panel;
  }
}
