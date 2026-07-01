package com.smartcity.grid.ui;

import com.smartcity.grid.model.GridAlert;
import com.smartcity.grid.model.LoadTransferPlan;
import com.smartcity.grid.model.Operator;
import com.smartcity.grid.service.*;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Main dashboard layout containing all panels.
 */
public class DashboardPanel extends JPanel {
  private final ZoneTopologyPanel topologyPanel;
  private final AlertPanel alertPanel;
  private final SimulatorControlPanel simulatorPanel;
  private final AnalyticsPanel analyticsPanel;
  private final AuditLogPanel auditLogPanel;
  private final WeatherOverlayPanel weatherPanel;
  private final RenewableOverlayPanel renewablePanel;

  private final MeterSimulatorService simulator;
  private final LoadAggregationService aggregator;
  private final AnomalyDetectionService anomalyDetector;
  private final LoadSheddingService loadShedding;
  private final WeatherService weatherService;
  private final RenewableEnergyService renewableService;
  private final AuthService authService;

  private Operator currentOperator;
  private JFrame parentFrame;
  private StatusBar statusBar;
  private boolean isSheddingDialogOpen = false;

  public DashboardPanel(AuthService authService) {
    this.authService = authService;
    setLayout(new BorderLayout(5, 5));
    setBackground(new Color(20, 24, 33));

    // Initialize services
    simulator = new MeterSimulatorService();
    aggregator = new LoadAggregationService();
    anomalyDetector = new AnomalyDetectionService();
    loadShedding = new LoadSheddingService();
    weatherService = new WeatherService();
    renewableService = new RenewableEnergyService(weatherService);

    // Initialize UI panels
    topologyPanel = new ZoneTopologyPanel();
    topologyPanel.setRenewableService(renewableService);

    alertPanel = new AlertPanel();
    simulatorPanel = new SimulatorControlPanel(simulator);
    analyticsPanel = new AnalyticsPanel();
    auditLogPanel = new AuditLogPanel();
    weatherPanel = new WeatherOverlayPanel(weatherService);
    renewablePanel = new RenewableOverlayPanel(renewableService);

    buildLayout();
    setupServiceCallbacks();
  }

  private void buildLayout() {
    // Main content: tabbed pane for Dashboard / Analytics / Audit
    JTabbedPane mainTabs = new JTabbedPane();
    mainTabs.setFont(new Font("Segoe UI", Font.BOLD, 12));
    mainTabs.setBackground(new Color(25, 29, 38));
    mainTabs.setForeground(new Color(200, 210, 220));

    // --- Dashboard Tab ---
    JPanel dashboardTab = new JPanel(new BorderLayout(5, 5));
    dashboardTab.setBackground(new Color(20, 24, 33));

    // Top half: topology panel
    JPanel topSection = new JPanel(new BorderLayout(5, 0));
    topSection.setOpaque(false);
    topSection.add(topologyPanel, BorderLayout.CENTER);

    // Right sidebar with weather + renewable
    JPanel rightSidebar = new JPanel();
    rightSidebar.setLayout(new BoxLayout(rightSidebar, BoxLayout.Y_AXIS));
    rightSidebar.setBackground(new Color(25, 29, 38));
    rightSidebar.setPreferredSize(new Dimension(210, 0));
    rightSidebar.add(weatherPanel);
    rightSidebar.add(Box.createVerticalStrut(5));
    rightSidebar.add(renewablePanel);
    topSection.add(rightSidebar, BorderLayout.EAST);

    dashboardTab.add(topSection, BorderLayout.CENTER);

    // Bottom half: alerts + simulator
    JPanel bottomSection = new JPanel(new GridLayout(1, 2, 5, 0));
    bottomSection.setBackground(new Color(20, 24, 33));
    bottomSection.setPreferredSize(new Dimension(0, 220));

    alertPanel.setPreferredSize(new Dimension(400, 200));
    simulatorPanel.setPreferredSize(new Dimension(350, 200));

    bottomSection.add(alertPanel);
    bottomSection.add(simulatorPanel);

    dashboardTab.add(bottomSection, BorderLayout.SOUTH);

    mainTabs.addTab("Dashboard", dashboardTab);
    mainTabs.addTab("Analytics", analyticsPanel);
    mainTabs.addTab("Audit Log", auditLogPanel);

    // Listen for tab change to refresh data
    mainTabs.addChangeListener(e -> {
      int idx = mainTabs.getSelectedIndex();
      if (idx == 1) analyticsPanel.refreshCharts();
      else if (idx == 2) auditLogPanel.refreshLog();
    });

    add(mainTabs, BorderLayout.CENTER);
  }

  private void setupServiceCallbacks() {
    // After each aggregation, run anomaly detection + load shedding
    aggregator.setOnAggregationComplete(() -> {
      List<GridAlert> alerts = anomalyDetector.detectAnomalies();
      if (!alerts.isEmpty()) {
        SwingUtilities.invokeLater(() -> alertPanel.refreshAlerts());
      }

      List<LoadTransferPlan> plans = loadShedding.generateRecommendations();
      if (!plans.isEmpty()) {
        SwingUtilities.invokeLater(() -> showLoadSheddingDialog(plans));
      }
    });

    // Alert callback for live updates
    anomalyDetector.setAlertCallback(alerts -> {
      SwingUtilities.invokeLater(() -> alertPanel.refreshAlerts());
    });

    // Load shedding callback
    loadShedding.setRecommendationCallback(plans -> {
      SwingUtilities.invokeLater(() -> showLoadSheddingDialog(plans));
    });
  }

  private void showLoadSheddingDialog(List<LoadTransferPlan> plans) {
    if (plans.isEmpty() || parentFrame == null || isSheddingDialogOpen) return;

    isSheddingDialogOpen = true;
    LoadSheddingDialog dialog = new LoadSheddingDialog(
        parentFrame, plans, currentOperator);
        
    dialog.addWindowListener(new java.awt.event.WindowAdapter() {
        @Override
        public void windowClosed(java.awt.event.WindowEvent e) {
            isSheddingDialogOpen = false;
        }
    });

    dialog.setVisible(true);
  }

  /**
   * Start all background services and UI refreshes.
   */
  public void startServices() {
    topologyPanel.startRefresh();
    alertPanel.startRefresh();
    weatherPanel.startRefresh();
    renewablePanel.startRefresh();

    // Start weather service
    weatherService.start();

    // Start aggregation service
    aggregator.start();
  }

  /**
   * Stop all services gracefully.
   */
  public void stopServices() {
    simulator.stop();
    aggregator.stop();
    weatherService.stop();
    topologyPanel.stopRefresh();
    alertPanel.stopRefresh();
    weatherPanel.stopRefresh();
    renewablePanel.stopRefresh();

    if (statusBar != null) statusBar.stopRefresh();
  }

  public void setCurrentOperator(Operator operator) {
    this.currentOperator = operator;
  }

  public void setParentFrame(JFrame frame) {
    this.parentFrame = frame;
  }

  public void setStatusBar(StatusBar statusBar) {
    this.statusBar = statusBar;
  }

  public MeterSimulatorService getSimulator() { return simulator; }
  public AnalyticsPanel getAnalyticsPanel() { return analyticsPanel; }
  public AuditLogPanel getAuditLogPanel() { return auditLogPanel; }
}
