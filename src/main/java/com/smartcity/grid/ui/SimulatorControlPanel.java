package com.smartcity.grid.ui;

import com.smartcity.grid.service.MeterSimulatorService;

import javax.swing.*;
import java.awt.*;

/**
 * Control panel for the meter reading simulator.
 */
public class SimulatorControlPanel extends JPanel {
  private final MeterSimulatorService simulator;
  private JButton startButton, stopButton;
  private JSlider speedSlider;
  private JLabel statsLabel, batchLabel, statusIndicator;
  private JProgressBar progressBar;

  public SimulatorControlPanel(MeterSimulatorService simulator) {
    this.simulator = simulator;
    setLayout(new BorderLayout(5, 5));
    setBackground(new Color(25, 29, 38));
    setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

    // Header
    JLabel header = new JLabel("Meter Simulator");
    header.setFont(new Font("Segoe UI", Font.BOLD, 13));
    header.setForeground(new Color(220, 225, 235));
    add(header, BorderLayout.NORTH);

    // Center: controls
    JPanel controlPanel = new JPanel(new GridBagLayout());
    controlPanel.setOpaque(false);
    GridBagConstraints gbc = new GridBagConstraints();
    gbc.insets = new Insets(4, 5, 4, 5);
    gbc.fill = GridBagConstraints.HORIZONTAL;

    // Buttons row
    gbc.gridx = 0; gbc.gridy = 0;
    startButton = createStyledButton("Start", new Color(46, 204, 113));
    controlPanel.add(startButton, gbc);

    gbc.gridx = 1;
    stopButton = createStyledButton("Stop", new Color(231, 76, 60));
    stopButton.setEnabled(false);
    controlPanel.add(stopButton, gbc);

    // Status indicator
    gbc.gridx = 2;
    statusIndicator = new JLabel("Stopped");
    statusIndicator.setFont(new Font("Segoe UI", Font.BOLD, 11));
    statusIndicator.setForeground(new Color(149, 165, 186));
    controlPanel.add(statusIndicator, gbc);

    // Speed slider
    gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1;
    JLabel speedLabel = new JLabel("Speed:");
    speedLabel.setForeground(new Color(160, 175, 195));
    speedLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    controlPanel.add(speedLabel, gbc);

    gbc.gridx = 1; gbc.gridwidth = 2;
    speedSlider = new JSlider(1, 10, 1);
    speedSlider.setOpaque(false);
    speedSlider.setMajorTickSpacing(3);
    speedSlider.setMinorTickSpacing(1);
    speedSlider.setPaintTicks(true);
    speedSlider.setForeground(new Color(160, 175, 195));
    speedSlider.setFont(new Font("Segoe UI", Font.PLAIN, 9));
    controlPanel.add(speedSlider, gbc);

    // Progress bar
    gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3;
    progressBar = new JProgressBar();
    progressBar.setStringPainted(true);
    progressBar.setString("Idle");
    progressBar.setFont(new Font("Segoe UI", Font.PLAIN, 10));
    progressBar.setPreferredSize(new Dimension(0, 18));
    controlPanel.add(progressBar, gbc);

    // Stats labels
    gbc.gridy = 3;
    statsLabel = new JLabel("Total readings: 0");
    statsLabel.setForeground(new Color(140, 155, 175));
    statsLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    controlPanel.add(statsLabel, gbc);

    gbc.gridy = 4;
    batchLabel = new JLabel("Batches: 0 | Last: 0 readings");
    batchLabel.setForeground(new Color(120, 135, 155));
    batchLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
    controlPanel.add(batchLabel, gbc);

    add(controlPanel, BorderLayout.CENTER);

    // Configure callbacks
    setupActions();
  }

  private void setupActions() {
    startButton.addActionListener(e -> {
      // Clear past alerts when simulation starts
      new com.smartcity.grid.dao.GridAlertDAO().deleteAllAlerts();

      simulator.setSpeedMultiplier(speedSlider.getValue());
      simulator.setStatsCallback(stats -> {
        SwingUtilities.invokeLater(() -> updateStats(stats));
      });
      simulator.start();
      startButton.setEnabled(false);
      stopButton.setEnabled(true);
      speedSlider.setEnabled(false);
      statusIndicator.setText("Running");
      statusIndicator.setForeground(new Color(46, 204, 113));
      progressBar.setIndeterminate(true);
      progressBar.setString("Generating readings...");
    });

    stopButton.addActionListener(e -> {
      simulator.stop();
      startButton.setEnabled(true);
      stopButton.setEnabled(false);
      speedSlider.setEnabled(true);
      statusIndicator.setText("Stopped");
      statusIndicator.setForeground(new Color(231, 76, 60));
      progressBar.setIndeterminate(false);
      progressBar.setString("Stopped");
    });

    speedSlider.addChangeListener(e -> {
      if (simulator.isRunning()) {
        simulator.setSpeedMultiplier(speedSlider.getValue());
      }
    });
  }

  private void updateStats(MeterSimulatorService.SimulatorStats stats) {
    statsLabel.setText(String.format("Total readings: %,d", stats.totalReadings()));
    batchLabel.setText(String.format("Batches: %d | Last: %,d readings | Meters: %,d",
        stats.batchCount(), stats.lastBatchSize(), stats.totalMeters()));
    progressBar.setString(String.format("Batch #%d — %,d readings", stats.batchCount(), stats.lastBatchSize()));
  }

  private JButton createStyledButton(String text, Color bgColor) {
    JButton btn = new JButton(text);
    btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
    btn.setBackground(bgColor);
    btn.setForeground(Color.WHITE);
    btn.setFocusPainted(false);
    btn.setBorderPainted(false);
    btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    btn.setPreferredSize(new Dimension(90, 30));
    return btn;
  }
}
