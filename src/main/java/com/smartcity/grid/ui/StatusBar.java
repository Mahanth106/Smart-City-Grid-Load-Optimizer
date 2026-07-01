package com.smartcity.grid.ui;

import com.smartcity.grid.config.DatabaseConfig;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Status bar at the bottom of the main frame.
 */
public class StatusBar extends JPanel {
  private final JLabel dbStatusLabel;
  private final JLabel simulatorStatusLabel;
  private final JLabel userLabel;
  private final JLabel timeLabel;
  private Timer refreshTimer;

  public StatusBar() {
    setLayout(new BorderLayout());
    setBackground(new Color(22, 26, 35));
    setPreferredSize(new Dimension(0, 28));
    setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(45, 55, 70)));

    // Left side
    JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 4));
    leftPanel.setOpaque(false);

    dbStatusLabel = createStatusLabel("DB: Checking...", new Color(241, 196, 15));
    simulatorStatusLabel = createStatusLabel("Simulator: Idle", new Color(149, 165, 186));
    leftPanel.add(dbStatusLabel);
    leftPanel.add(simulatorStatusLabel);
    add(leftPanel, BorderLayout.WEST);

    // Right side
    JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 4));
    rightPanel.setOpaque(false);

    userLabel = createStatusLabel("Not logged in", new Color(149, 165, 186));
    timeLabel = createStatusLabel("", new Color(120, 135, 155));
    rightPanel.add(userLabel);
    rightPanel.add(timeLabel);
    add(rightPanel, BorderLayout.EAST);

    // Refresh timer
    refreshTimer = new Timer(5000, e -> refreshStatus());
    refreshTimer.start();
    refreshStatus();
  }

  private void refreshStatus() {
    // DB status
    SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
      @Override
      protected Boolean doInBackground() {
        return DatabaseConfig.getInstance().isHealthy();
      }

      @Override
      protected void done() {
        try {
          boolean healthy = get();
          if (healthy) {
            dbStatusLabel.setText("DB: Connected");
            dbStatusLabel.setForeground(new Color(46, 204, 113));
          } else {
            dbStatusLabel.setText("DB: Disconnected");
            dbStatusLabel.setForeground(new Color(231, 76, 60));
          }
        } catch (Exception e) {
          dbStatusLabel.setText("DB: Error");
          dbStatusLabel.setForeground(new Color(231, 76, 60));
        }
      }
    };
    worker.execute();

    // Time quantized to 5-second intervals as requested
    LocalDateTime now = LocalDateTime.now();
    int seconds = (now.getSecond() / 5) * 5;
    timeLabel.setText(String.format("%02d:%02d:%02d", now.getHour(), now.getMinute(), seconds));
  }

  public void setSimulatorStatus(boolean running) {
    if (running) {
      simulatorStatusLabel.setText("Simulator: Running");
      simulatorStatusLabel.setForeground(new Color(46, 204, 113));
    } else {
      simulatorStatusLabel.setText("Simulator: Idle");
      simulatorStatusLabel.setForeground(new Color(149, 165, 186));
    }
  }

  public void setUser(String userName, String role) {
    userLabel.setText(""+ userName +"["+ role +"]");
    userLabel.setForeground(new Color(52, 152, 219));
  }

  private JLabel createStatusLabel(String text, Color color) {
    JLabel label = new JLabel(text);
    label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    label.setForeground(color);
    return label;
  }

  public void stopRefresh() {
    if (refreshTimer != null) refreshTimer.stop();
  }
}
