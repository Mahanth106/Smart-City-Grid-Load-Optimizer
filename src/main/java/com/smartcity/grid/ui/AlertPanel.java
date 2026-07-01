package com.smartcity.grid.ui;

import com.smartcity.grid.dao.GridAlertDAO;
import com.smartcity.grid.model.GridAlert;
import com.smartcity.grid.util.ColorGradient;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panel showing live grid alerts with severity color coding.
 */
public class AlertPanel extends JPanel {
  private final JTable alertTable;
  private final DefaultTableModel tableModel;
  private final GridAlertDAO alertDAO = new GridAlertDAO();
  private final com.smartcity.grid.dao.OperatorActionDAO actionDAO = new com.smartcity.grid.dao.OperatorActionDAO();
  private Timer refreshTimer;
  private List<GridAlert> currentAlerts = java.util.Collections.emptyList();
  private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

  public AlertPanel() {
    setLayout(new BorderLayout());
    setBackground(new Color(25, 29, 38));

    // Header
    JLabel header = new JLabel(" Live Alerts");
    header.setFont(new Font("Segoe UI", Font.BOLD, 13));
    header.setForeground(new Color(220, 225, 235));
    header.setPreferredSize(new Dimension(0, 30));
    header.setOpaque(true);
    header.setBackground(new Color(30, 35, 48));
    add(header, BorderLayout.NORTH);

    // Table
    String[] columns = {"Severity","Zone","Type","Load (kW)","Time"};
    tableModel = new DefaultTableModel(columns, 0) {
      @Override
      public boolean isCellEditable(int row, int col) { return false; }
    };

    alertTable = new JTable(tableModel);
    alertTable.setBackground(new Color(25, 29, 38));
    alertTable.setForeground(new Color(200, 210, 220));
    alertTable.setGridColor(new Color(40, 48, 60));
    alertTable.setSelectionBackground(new Color(44, 62, 80));
    alertTable.setRowHeight(28);
    alertTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    alertTable.getTableHeader().setBackground(new Color(35, 40, 55));
    alertTable.getTableHeader().setForeground(new Color(160, 175, 195));
    alertTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));

    // Custom renderer for severity column
    alertTable.getColumnModel().getColumn(0).setCellRenderer(new SeverityCellRenderer());

    // Column widths
    alertTable.getColumnModel().getColumn(0).setPreferredWidth(70);
    alertTable.getColumnModel().getColumn(1).setPreferredWidth(70);
    alertTable.getColumnModel().getColumn(2).setPreferredWidth(120);
    alertTable.getColumnModel().getColumn(3).setPreferredWidth(70);
    alertTable.getColumnModel().getColumn(4).setPreferredWidth(70);

    JScrollPane scrollPane = new JScrollPane(alertTable);
    scrollPane.setBorder(BorderFactory.createEmptyBorder());
    scrollPane.getViewport().setBackground(new Color(25, 29, 38));
    add(scrollPane, BorderLayout.CENTER);

    // Footer with count
    JLabel footer = new JLabel("Active alerts: 0");
    footer.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    footer.setForeground(new Color(130, 145, 165));
    footer.setPreferredSize(new Dimension(0, 22));
    footer.setOpaque(true);
    footer.setBackground(new Color(28, 32, 42));
    add(footer, BorderLayout.SOUTH);

    // Refresh timer
    refreshTimer = new Timer(3000, e -> refreshAlerts());
  }

  public void startRefresh() {
    refreshTimer.start();
    refreshAlerts();
  }

  public void stopRefresh() {
    refreshTimer.stop();
  }

  public void refreshAlerts() {
    SwingWorker<List<GridAlert>, Void> worker = new SwingWorker<>() {
      @Override
      protected List<GridAlert> doInBackground() {
        return alertDAO.getUnresolved();
      }

      @Override
      protected void done() {
        try {
          List<GridAlert> alerts = get();
          currentAlerts = alerts;
          tableModel.setRowCount(0);
          for (GridAlert a : alerts) {
            tableModel.addRow(new Object[]{
              a.getSeverity(),
              a.getZoneName(),
              a.getAlertType().replace("_",""),
              String.format("%.0f", a.getLoadAtAlert()),
              a.getCreatedTs().format(FORMATTER)
            });
          }

          // Update footer
          Component footer = getComponent(2);
          if (footer instanceof JLabel) {
            ((JLabel) footer).setText("Active alerts:"+ alerts.size());
          }
        } catch (Exception ignored) {}
      }
    };
    worker.execute();
  }

  /**
   * Custom cell renderer for severity column with color badges.
   */
  private static class SeverityCellRenderer extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
        boolean isSelected, boolean hasFocus, int row, int column) {
      JLabel label = (JLabel) super.getTableCellRendererComponent(
          table, value, isSelected, hasFocus, row, column);

      String severity = value != null ? value.toString() :"";
      Color severityColor = ColorGradient.getSeverityColor(severity);

      if (!isSelected) {
        label.setBackground(new Color(severityColor.getRed(),
            severityColor.getGreen(), severityColor.getBlue(), 50));
      }
      label.setForeground(severityColor);
      label.setFont(new Font("Segoe UI", Font.BOLD, 11));
      label.setHorizontalAlignment(SwingConstants.CENTER);

      return label;
    }
  }
}
