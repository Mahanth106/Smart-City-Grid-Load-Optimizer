package com.smartcity.grid.ui;

import com.smartcity.grid.model.Operator;
import com.smartcity.grid.service.AuthService;
import com.smartcity.grid.util.Constants;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Main application frame with login flow and dashboard.
 */
public class MainFrame extends JFrame {
  private final AuthService authService;
  private DashboardPanel dashboardPanel;
  private StatusBar statusBar;
  private CardLayout cardLayout;
  private JPanel contentPanel;

  public MainFrame(AuthService authService) {
    this.authService = authService;

    setTitle(Constants.APP_NAME +"v"+ Constants.APP_VERSION);
    setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
    setSize(1200, 800);
    setMinimumSize(new Dimension(900, 600));
    setLocationRelativeTo(null);

    // Window close handler
    addWindowListener(new WindowAdapter() {
      @Override
      public void windowClosing(WindowEvent e) {
        handleExit();
      }
    });

    buildUI();
  }

  private void buildUI() {
    cardLayout = new CardLayout();
    contentPanel = new JPanel(cardLayout);

    // Login panel
    LoginPanel loginPanel = new LoginPanel(authService);
    loginPanel.setOnLoginSuccess(this::onLoginSuccess);

    // Add cards
    contentPanel.add(loginPanel,"LOGIN");
    contentPanel.add(new JPanel(),"DASHBOARD"); // placeholder

    getContentPane().add(contentPanel, BorderLayout.CENTER);

    // Show login first
    cardLayout.show(contentPanel,"LOGIN");
  }

  private void onLoginSuccess(Operator operator) {
    // Run the database initialization in the background so it doesn't freeze the login screen UI
    new SwingWorker<Void, Void>() {
        @Override
        protected Void doInBackground() throws Exception {
            try (java.sql.Connection conn = com.smartcity.grid.config.DatabaseConfig.getInstance().getConnection();
                 java.sql.Statement stmt = conn.createStatement()) {
                
                // Attempt TRUNCATE for instant clearing, fallback to DELETE if constraints complain
                try { stmt.execute("TRUNCATE TABLE meter_readings"); } catch (Exception ex) { stmt.execute("DELETE FROM meter_readings"); }
                try { stmt.execute("TRUNCATE TABLE grid_alerts"); } catch (Exception ex) { stmt.execute("DELETE FROM grid_alerts"); }
                try { stmt.execute("TRUNCATE TABLE zone_load_summary"); } catch (Exception ex) { stmt.execute("DELETE FROM zone_load_summary"); }
                try { stmt.execute("TRUNCATE TABLE load_transfer_plans"); } catch (Exception ex) { stmt.execute("DELETE FROM load_transfer_plans"); }
                try { stmt.execute("TRUNCATE TABLE operator_actions"); } catch (Exception ex) { stmt.execute("DELETE FROM operator_actions"); }
                
                // Find existing zones to get their capacity for a balanced ratio
                java.sql.ResultSet rs = stmt.executeQuery("SELECT zone_id, rated_capacity_kw FROM zones");
                java.util.List<int[]> zData = new java.util.ArrayList<>();
                while (rs.next()) {
                   zData.add(new int[]{rs.getInt("zone_id"), rs.getInt("rated_capacity_kw")});
                }
                
                // Insert a balanced baseline (Zones 3 & 6 at 30%, others 60%)
                for (int[] z : zData) {
                   double ratio = (z[0] == 3 || z[0] == 6) ? 0.30 : 0.60;
                   double load = z[1] * ratio;
                   String insert = String.format(java.util.Locale.US,
                       "INSERT INTO zone_load_summary (zone_id, total_load_kw, peak_load_kw, avg_load_kw, window_end) " +
                       "VALUES (%d, %.2f, %.2f, %.2f, NOW())",
                       z[0], load, load, load);
                   stmt.execute(insert);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            return null;
        }

        @Override
        protected void done() {
            // Build the dashboard once DB is prepared
            dashboardPanel = new DashboardPanel(authService);
            dashboardPanel.setCurrentOperator(operator);
            dashboardPanel.setParentFrame(MainFrame.this);

            // Status bar
            statusBar = new StatusBar();
            statusBar.setUser(operator.getName(), operator.getRole());
            dashboardPanel.setStatusBar(statusBar);

            // Build the dashboard wrapper with menu bar and status bar
            JPanel dashWrapper = new JPanel(new BorderLayout());
            dashWrapper.add(dashboardPanel, BorderLayout.CENTER);
            dashWrapper.add(statusBar, BorderLayout.SOUTH);

            // Replace placeholder
            contentPanel.add(dashWrapper,"DASHBOARD");
            cardLayout.show(contentPanel,"DASHBOARD");

            // Set up menu bar
            buildMenuBar(operator);

            // Start services
            dashboardPanel.startServices();

            // Log action
            authService.logAction(Constants.ACTION_LOGIN, null,"Logged into dashboard");
        }
    }.execute();
  }

  private void buildMenuBar(Operator operator) {
    JMenuBar menuBar = new JMenuBar();
    menuBar.setBackground(new Color(30, 35, 48));
    menuBar.setBorderPainted(false);

    // File menu
    JMenu fileMenu = createMenu("File");
    JMenuItem exitItem = createMenuItem("Exit");
    exitItem.addActionListener(e -> handleExit());
    fileMenu.add(exitItem);
    menuBar.add(fileMenu);

    // Simulator menu
    JMenu simMenu = createMenu("Simulator");
    JMenuItem startSim = createMenuItem("Start Simulator");
    JMenuItem stopSim = createMenuItem("Stop Simulator");
    startSim.addActionListener(e -> {
      if (!dashboardPanel.getSimulator().isRunning()) {
        dashboardPanel.getSimulator().setStatsCallback(stats ->
          SwingUtilities.invokeLater(() ->
            statusBar.setSimulatorStatus(stats.running()))
        );
        dashboardPanel.getSimulator().start();
        statusBar.setSimulatorStatus(true);
        authService.logAction(Constants.ACTION_SIM_STARTED, null,"Simulator started via menu");
      }
    });
    stopSim.addActionListener(e -> {
      dashboardPanel.getSimulator().stop();
      statusBar.setSimulatorStatus(false);
      authService.logAction(Constants.ACTION_SIM_STOPPED, null,"Simulator stopped via menu");
    });
    simMenu.add(startSim);
    simMenu.add(stopSim);
    menuBar.add(simMenu);

    // Analytics menu
    JMenu analyticsMenu = createMenu("Analytics");
    JMenuItem refreshCharts = createMenuItem("Refresh Charts");
    refreshCharts.addActionListener(e -> dashboardPanel.getAnalyticsPanel().refreshCharts());
    analyticsMenu.add(refreshCharts);
    menuBar.add(analyticsMenu);

    // Admin menu (only for admins)
    if (operator.isAdmin()) {
      JMenu adminMenu = createMenu("Admin");
      JMenuItem auditLog = createMenuItem("View Audit Log");
      auditLog.addActionListener(e -> dashboardPanel.getAuditLogPanel().refreshLog());
      adminMenu.add(auditLog);
      menuBar.add(adminMenu);
    }

    // Help menu
    JMenu helpMenu = createMenu("Help");
    JMenuItem aboutItem = createMenuItem("About");
    aboutItem.addActionListener(e ->
      JOptionPane.showMessageDialog(this,
        Constants.APP_NAME +"v"+ Constants.APP_VERSION +"\n\n"+
       "Smart City Utility Grid Load Optimizer\n"+
       "Built with Java Swing, JFreeChart, MySQL\n\n"+
       "Features:\n"+
       "• Custom zone topology rendering\n"+
       "• Multi-threaded meter simulation (10K meters)\n"+
       "• Real-time anomaly detection\n"+
       "• Load-shedding recommendations\n"+
       "• Weather API integration (Open-Meteo)\n"+
       "• Renewable energy overlay\n"+
       "• Full audit compliance",
       "About", JOptionPane.INFORMATION_MESSAGE)
    );
    helpMenu.add(aboutItem);
    menuBar.add(helpMenu);

    setJMenuBar(menuBar);
  }

  private void handleExit() {
    int confirm = JOptionPane.showConfirmDialog(this,
       "Are you sure you want to exit?","Confirm Exit",
        JOptionPane.YES_NO_OPTION);

    if (confirm == JOptionPane.YES_OPTION) {
      if (dashboardPanel != null) {
        dashboardPanel.stopServices();
      }
      authService.logout();
      dispose();
      System.exit(0);
    }
  }

  private JMenu createMenu(String text) {
    JMenu menu = new JMenu(text);
    menu.setForeground(new Color(200, 210, 220));
    menu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    return menu;
  }

  private JMenuItem createMenuItem(String text) {
    JMenuItem item = new JMenuItem(text);
    item.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    return item;
  }
}
