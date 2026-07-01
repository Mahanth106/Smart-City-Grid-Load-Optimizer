package com.smartcity.grid.ui;

import com.smartcity.grid.service.RenewableEnergyService;

import javax.swing.*;
import java.awt.*;

/**
 * Panel showing renewable energy source status and output.
 */
public class RenewableOverlayPanel extends JPanel {
  private final RenewableEnergyService renewableService;
  private Timer refreshTimer;
  private java.util.List<RenewableEnergyService.RenewableSource> sources;

  public RenewableOverlayPanel(RenewableEnergyService renewableService) {
    this.renewableService = renewableService;
    setBackground(new Color(25, 29, 38));
    setPreferredSize(new Dimension(200, 120));
    setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
  }

  public void startRefresh() {
    refreshTimer = new Timer(10000, e -> {
      renewableService.updateOutputs();
      repaint();
    });
    refreshTimer.start();
  }

  public void stopRefresh() {
    if (refreshTimer != null) refreshTimer.stop();
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2d = (Graphics2D) g;
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

    // Card background (translucent)
    g2d.setColor(new Color(25, 30, 40, 200));
    g2d.fillRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 16, 16);
    // Subtle glassy border
    g2d.setColor(new Color(255, 255, 255, 40));
    g2d.setStroke(new BasicStroke(1.2f));
    g2d.drawRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 16, 16);

    g2d.setFont(new Font("Segoe UI", Font.BOLD, 12));
    g2d.setColor(new Color(46, 204, 113));
    g2d.drawString("Renewable Energy", 15, 28);

    g2d.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    g2d.setColor(new Color(180, 190, 205));

    int y = 48;
    // Query zone outputs
    for (int zoneId = 1; zoneId <= 6; zoneId++) {
      double output = renewableService.getZoneRenewableOutput(zoneId);
      if (output > 0) {
        String icon ="";
        g2d.drawString(String.format("%s Zone %d: %.1f kW", icon, zoneId, output), 15, y);
        y += 18;
        if (y > getHeight() - 20) break;
      }
    }

    if (y == 48) {
      g2d.setColor(new Color(120, 135, 155));
      g2d.setFont(new Font("Segoe UI", Font.ITALIC, 11));
      g2d.drawString("No active sources", 15, 55);
    }
  }
}
