package com.smartcity.grid.ui;

import com.smartcity.grid.dao.ZoneDAO;
import com.smartcity.grid.model.Zone;
import com.smartcity.grid.service.RenewableEnergyService;
import com.smartcity.grid.util.ColorGradient;
import com.smartcity.grid.util.GeoJsonParser;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.List;

/**
 * Custom Swing panel that renders the zone topology map using paintComponent.
 * Zone polygons are deserialized from DB JSON and drawn with dynamic color-coding.
 */
public class ZoneTopologyPanel extends JPanel {
  private List<Zone> zones;
  private final ZoneDAO zoneDAO = new ZoneDAO();
  private RenewableEnergyService renewableService;
  private Timer refreshTimer;
  private Timer pulseTimer;
  private float pulsePhase = 0f;
  private Zone hoveredZone = null;
  private Zone selectedZone = null;

  // Pan & zoom
  private double scale = 1.0;
  private double translateX = 20, translateY = 20;
  private Point lastDragPoint;

  // Substation positions (computed from zone centroids)
  private java.util.Map<Integer, double[]> substationPositions = new java.util.HashMap<>();

  public ZoneTopologyPanel() {
    setBackground(new Color(20, 24, 33));
    setPreferredSize(new Dimension(650, 420));

    setupMouseListeners();
    setupTimers();
  }

  public void setRenewableService(RenewableEnergyService service) {
    this.renewableService = service;
  }

  private void setupMouseListeners() {
    addMouseMotionListener(new MouseMotionAdapter() {
      @Override
      public void mouseMoved(MouseEvent e) {
        Zone prev = hoveredZone;
        hoveredZone = findZoneAt(e.getPoint());
        if (hoveredZone != prev) {
          if (hoveredZone != null) {
            setToolTipText(String.format("<html><b>%s</b><br>Load: %.0f / %.0f kW (%.0f%%)<br>Status: %s</html>",
              hoveredZone.getZoneName(),
              hoveredZone.getCurrentLoadKw(),
              hoveredZone.getRatedCapacityKw(),
              hoveredZone.getLoadPercentage() * 100,
              getStatusText(hoveredZone.getLoadPercentage())));
          } else {
            setToolTipText(null);
          }
          repaint();
        }
      }
    });

    addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent e) {
        selectedZone = findZoneAt(e.getPoint());
        repaint();
      }

      @Override
      public void mousePressed(MouseEvent e) {
        lastDragPoint = e.getPoint();
      }
    });

    addMouseMotionListener(new MouseMotionAdapter() {
      @Override
      public void mouseDragged(MouseEvent e) {
        if (lastDragPoint != null) {
          translateX += (e.getX() - lastDragPoint.x) / scale;
          translateY += (e.getY() - lastDragPoint.y) / scale;
          lastDragPoint = e.getPoint();
          repaint();
        }
      }
    });

    addMouseWheelListener(e -> {
      double oldScale = scale;
      if (e.getWheelRotation() < 0) {
        scale = Math.min(3.0, scale * 1.1);
      } else {
        scale = Math.max(0.3, scale / 1.1);
      }
      // Adjust translation to zoom toward mouse
      double mx = e.getX(), my = e.getY();
      translateX += mx / scale - mx / oldScale;
      translateY += my / scale - my / oldScale;
      repaint();
    });
  }

  private void setupTimers() {
    // Refresh data every 2 seconds
    refreshTimer = new Timer(2000, e -> refreshData());

    // Pulse animation for critical zones
    pulseTimer = new Timer(50, e -> {
      pulsePhase += 0.1f;
      if (pulsePhase > 2 * Math.PI) pulsePhase = 0;
      repaint();
    });
  }

  public void startRefresh() {
    refreshTimer.start();
    pulseTimer.start();
    refreshData();
  }

  public void stopRefresh() {
    refreshTimer.stop();
    pulseTimer.stop();
  }

  public void refreshData() {
    SwingWorker<List<Zone>, Void> worker = new SwingWorker<>() {
      @Override
      protected List<Zone> doInBackground() {
        return zoneDAO.findAllWithSummaryLoad();
      }

      @Override
      protected void done() {
        try {
          zones = get();
          parseGeometries();
          computeSubstationPositions();
          repaint();
        } catch (Exception ex) {
          // Silently retry on next cycle
        }
      }
    };
    worker.execute();
  }

  private void parseGeometries() {
    if (zones == null) return;
    for (Zone z : zones) {
      if (z.getPolygon() == null && z.getGeometryJson() != null) {
        z.setPolygon(GeoJsonParser.parsePolygon(z.getGeometryJson()));
        z.setLabelOffset(GeoJsonParser.parseLabelOffset(z.getGeometryJson()));
      }
    }
  }

  private void computeSubstationPositions() {
    substationPositions.clear();
    if (zones == null) return;

    java.util.Map<Integer, java.util.List<double[]>> centroids = new java.util.HashMap<>();
    for (Zone z : zones) {
      if (z.getPolygon() != null && !z.getPolygon().isEmpty()) {
        double[] c = GeoJsonParser.computeCentroid(z.getPolygon());
        centroids.computeIfAbsent(z.getSubstationId(), k -> new java.util.ArrayList<>()).add(c);
      }
    }

    for (var entry : centroids.entrySet()) {
      double cx = 0, cy = 0;
      for (double[] c : entry.getValue()) { cx += c[0]; cy += c[1]; }
      cx /= entry.getValue().size();
      cy /= entry.getValue().size();
      // Position substation slightly offset
      substationPositions.put(entry.getKey(), new double[]{cx, cy - 30});
    }
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2d = (Graphics2D) g;

    // Anti-aliasing
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
    g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

    // Apply transform (pan & zoom)
    AffineTransform original = g2d.getTransform();
    g2d.scale(scale, scale);
    g2d.translate(translateX, translateY);

    // Draw grid background
    drawGridBackground(g2d);

    if (zones == null || zones.isEmpty()) {
      drawNoDataMessage(g2d);
      g2d.setTransform(original);
      return;
    }

    // Draw feeder lines from zones to substations
    drawFeederLines(g2d);

    // Draw zone polygons
    for (Zone zone : zones) {
      drawZone(g2d, zone);
    }

    // Draw substations
    drawSubstations(g2d);

    // Draw legend
    g2d.setTransform(original);
    drawLegend(g2d);

    // Draw title
    drawTitle(g2d);
  }

  private void drawGridBackground(Graphics2D g2d) {
    GradientPaint bg = new GradientPaint(0, 0, new Color(15, 20, 28), 0, getHeight(), new Color(25, 30, 45));
    g2d.setPaint(bg);
    g2d.fillRect((int)-translateX, (int)-translateY, 2000, 2000); // cover panning

    g2d.setColor(new Color(60, 75, 100, 180));
    for (int x = -500; x < 1500; x += 30) {
      for (int y = -500; y < 1500; y += 30) {
        g2d.fillRect(x, y, 2, 2);
      }
    }
  }

  private void drawZone(Graphics2D g2d, Zone zone) {
    List<double[]> polygon = zone.getPolygon();
    if (polygon == null || polygon.size() < 3) return;

    // Build polygon path
    Path2D path = new Path2D.Double();
    path.moveTo(polygon.get(0)[0], polygon.get(0)[1]);
    for (int i = 1; i < polygon.size(); i++) {
      path.lineTo(polygon.get(i)[0], polygon.get(i)[1]);
    }
    path.closePath();

    double loadPct = zone.getLoadPercentage();

    // Fill with gradient color
    Color fillColor = ColorGradient.getLoadFillColor(loadPct);

    // Pulse effect for critical zones
    if (loadPct >= 1.0) {
      float pulse = (float) (0.5 + 0.5 * Math.sin(pulsePhase));
      int alpha = (int) (150 + 105 * pulse);
      fillColor = new Color(fillColor.getRed(), fillColor.getGreen(),
                 fillColor.getBlue(), Math.min(255, alpha));
    }

    Rectangle2D bounds = path.getBounds2D();
    RoundRectangle2D.Double roundedShape = new RoundRectangle2D.Double(
        bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight(), 15, 15
    );

    int r = fillColor.getRed();
    int g = fillColor.getGreen();
    int b = fillColor.getBlue();
    int a = fillColor.getAlpha();
    Color topColor = new Color(Math.min(255, r + 40), Math.min(255, g + 40), Math.min(255, b + 40), a);
    Color bottomColor = new Color(Math.max(0, r - 30), Math.max(0, g - 30), Math.max(0, b - 30), a);

    GradientPaint gp = new GradientPaint(
        (float)bounds.getMinX(), (float)bounds.getMinY(), topColor,
        (float)bounds.getMaxX(), (float)bounds.getMaxY(), bottomColor
    );
    g2d.setPaint(gp);
    g2d.fill(roundedShape);

    // Highlight hovered/selected zone
    if (zone == hoveredZone || zone == selectedZone) {
      g2d.setStroke(new BasicStroke(3f));
      g2d.setColor(Color.WHITE);
    } else {
      g2d.setStroke(new BasicStroke(1.5f));
      g2d.setColor(new Color(100, 120, 150));
    }
    g2d.draw(roundedShape);

    // Draw glow for critical zones
    if (loadPct >= 0.9) {
      float glowAlpha = (float) (0.3 + 0.2 * Math.sin(pulsePhase));
      g2d.setColor(new Color(231, 76, 60, (int)(glowAlpha * 255)));
      g2d.setStroke(new BasicStroke(5f));
      g2d.draw(roundedShape);
    }

    // Draw zone label
    double[] labelPos = zone.getLabelOffset();
    if (labelPos == null) labelPos = GeoJsonParser.computeCentroid(polygon);

    Color textColor = ColorGradient.getTextColor(fillColor);
    g2d.setColor(textColor);
    g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));

    String label = zone.getZoneName();
    FontMetrics fm = g2d.getFontMetrics();
    g2d.drawString(label,
        (float) (labelPos[0] - fm.stringWidth(label) / 2.0),
        (float) (labelPos[1] - 8));

    // Load percentage
    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    String loadStr = String.format("%.0f%%", loadPct * 100);
    fm = g2d.getFontMetrics();
    g2d.drawString(loadStr,
        (float) (labelPos[0] - fm.stringWidth(loadStr) / 2.0),
        (float) (labelPos[1] + 8));

    // Power reading
    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
    String powerStr = String.format("%.0f kW", zone.getCurrentLoadKw());
    fm = g2d.getFontMetrics();
    g2d.setColor(new Color(textColor.getRed(), textColor.getGreen(),
                textColor.getBlue(), 180));
    g2d.drawString(powerStr,
        (float) (labelPos[0] - fm.stringWidth(powerStr) / 2.0),
        (float) (labelPos[1] + 22));

    // Renewable energy icon if applicable
    if (renewableService != null) {
      double renewableOutput = renewableService.getZoneRenewableOutput(zone.getZoneId());
      if (renewableOutput > 0) {
        g2d.setColor(new Color(46, 204, 113));
        g2d.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        String renewStr = String.format("%.0f kW", renewableOutput);
        fm = g2d.getFontMetrics();
        g2d.drawString(renewStr,
          (float)(labelPos[0] - fm.stringWidth(renewStr) / 2.0),
          (float)(labelPos[1] + 35));
      }
    }
  }

  private void drawFeederLines(Graphics2D g2d) {
    if (zones == null) return;

    for (Zone zone : zones) {
      double[] subPos = substationPositions.get(zone.getSubstationId());
      if (subPos == null || zone.getPolygon() == null) continue;

      double[] centroid = GeoJsonParser.computeCentroid(zone.getPolygon());

      // Line thickness proportional to load
      float thickness = (float) Math.max(1, Math.min(4, zone.getLoadPercentage() * 3));
      g2d.setStroke(new BasicStroke(thickness, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

      Color lineColor = ColorGradient.getLoadColor(zone.getLoadPercentage());
      g2d.setColor(new Color(lineColor.getRed(), lineColor.getGreen(),
                  lineColor.getBlue(), 120));

      g2d.drawLine((int) centroid[0], (int) centroid[1],
             (int) subPos[0], (int) subPos[1]);
    }
  }

  private void drawSubstations(Graphics2D g2d) {
    for (var entry : substationPositions.entrySet()) {
      double[] pos = entry.getValue();
      int x = (int) pos[0] - 20;
      int y = (int) pos[1] - 12;

      // Rounded rectangle
      RoundRectangle2D rect = new RoundRectangle2D.Double(x, y, 40, 24, 8, 8);

      g2d.setColor(new Color(52, 73, 94, 200));
      g2d.fill(rect);
      g2d.setColor(new Color(149, 165, 186));
      g2d.setStroke(new BasicStroke(1.5f));
      g2d.draw(rect);

      g2d.setColor(new Color(236, 240, 241));
      g2d.setFont(new Font("Segoe UI", Font.BOLD, 9));
      String label ="S"+ entry.getKey();
      FontMetrics fm = g2d.getFontMetrics();
      g2d.drawString(label,
          (float) (pos[0] - fm.stringWidth(label) / 2.0),
          (float) (pos[1] + 4));
    }
  }

  private void drawLegend(Graphics2D g2d) {
    int lx = getWidth() - 160;
    int ly = 15;

    // Background
    g2d.setColor(new Color(30, 35, 50, 210));
    g2d.fillRoundRect(lx - 10, ly - 5, 155, 130, 10, 10);
    g2d.setColor(new Color(100, 120, 150));
    g2d.drawRoundRect(lx - 10, ly - 5, 155, 130, 10, 10);

    g2d.setFont(new Font("Segoe UI", Font.BOLD, 11));
    g2d.setColor(new Color(220, 220, 230));
    g2d.drawString("Load Status", lx, ly + 12);

    String[] labels = {"Normal (< 60%)","Warning (60-80%)","High (80-90%)",
            "Critical (90-100%)","Overload (> 100%)"};
    double[] values = {0.3, 0.7, 0.85, 0.95, 1.1};

    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 10));
    for (int i = 0; i < labels.length; i++) {
      int y = ly + 28 + i * 20;
      g2d.setColor(ColorGradient.getLoadColor(values[i]));
      g2d.fillRoundRect(lx, y - 8, 14, 14, 4, 4);
      g2d.setColor(new Color(200, 205, 215));
      g2d.drawString(labels[i], lx + 20, y + 4);
    }
  }

  private void drawTitle(Graphics2D g2d) {
    g2d.setFont(new Font("Segoe UI", Font.BOLD, 14));
    g2d.setColor(new Color(200, 210, 225));
    g2d.drawString("Zone Topology Map", 15, 25);

    if (zones != null) {
      g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
      g2d.setColor(new Color(140, 155, 175));
      g2d.drawString(zones.size() +"zones • Live", 15, 42);
    }
  }

  private void drawNoDataMessage(Graphics2D g2d) {
    g2d.setColor(new Color(150, 160, 180));
    g2d.setFont(new Font("Segoe UI", Font.ITALIC, 14));
    String msg ="Waiting for data... Start the simulator to see live zones.";
    FontMetrics fm = g2d.getFontMetrics();
    g2d.drawString(msg, 200 - fm.stringWidth(msg) / 2, 200);
  }

  private Zone findZoneAt(Point screenPoint) {
    if (zones == null) return null;

    // Convert screen point to world coords
    double wx = screenPoint.x / scale - translateX;
    double wy = screenPoint.y / scale - translateY;

    for (Zone z : zones) {
      List<double[]> polygon = z.getPolygon();
      if (polygon != null && polygon.size() >= 3) {
        Path2D path = new Path2D.Double();
        path.moveTo(polygon.get(0)[0], polygon.get(0)[1]);
        for (int i = 1; i < polygon.size(); i++) {
          path.lineTo(polygon.get(i)[0], polygon.get(i)[1]);
        }
        path.closePath();
        if (path.contains(wx, wy)) return z;
      }
    }
    return null;
  }

  private String getStatusText(double loadPct) {
    if (loadPct >= 1.0) return"OVERLOADED";
    if (loadPct >= 0.9) return"CRITICAL";
    if (loadPct >= 0.8) return"HIGH";
    if (loadPct >= 0.6) return"WARNING";
    return"NORMAL";
  }

  public Zone getSelectedZone() { return selectedZone; }
  public List<Zone> getZones() { return zones; }
}
