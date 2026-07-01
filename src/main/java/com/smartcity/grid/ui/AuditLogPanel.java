package com.smartcity.grid.ui;

import com.smartcity.grid.dao.OperatorActionDAO;
import com.smartcity.grid.dao.OperatorDAO;
import com.smartcity.grid.model.Operator;
import com.smartcity.grid.model.OperatorAction;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Audit log viewer with filtering and search capabilities.
 */
public class AuditLogPanel extends JPanel {
  private final OperatorActionDAO actionDAO = new OperatorActionDAO();
  private final OperatorDAO operatorDAO = new OperatorDAO();
  private DefaultTableModel tableModel;
  private JTable auditTable;
  private JComboBox<String> operatorFilter;
  private JComboBox<String> actionTypeFilter;
  private JSpinner fromSpinner, toSpinner;
  private final LocalDateTime sessionStartTime = LocalDateTime.now();
  private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  public AuditLogPanel() {
    setLayout(new BorderLayout(5, 5));
    setBackground(new Color(25, 29, 38));

    buildFilterPanel();
    buildTable();
    buildFooter();
  }

  private void buildFilterPanel() {
    JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
    filterPanel.setBackground(new Color(30, 35, 48));
    filterPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

    JLabel titleLabel = new JLabel("Audit Trail");
    titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
    titleLabel.setForeground(new Color(220, 225, 235));
    filterPanel.add(titleLabel);

    filterPanel.add(createLabel("Operator:"));
    operatorFilter = new JComboBox<>(new String[]{"All"});
    operatorFilter.setPreferredSize(new Dimension(120, 28));
    filterPanel.add(operatorFilter);

    filterPanel.add(createLabel("Action:"));
    actionTypeFilter = new JComboBox<>(new String[]{
       "All","LOGIN","LOGOUT","PLAN_ACCEPTED","PLAN_REJECTED",
       "SIMULATOR_STARTED","SIMULATOR_STOPPED"
    });
    actionTypeFilter.setPreferredSize(new Dimension(140, 28));
    filterPanel.add(actionTypeFilter);

    JButton searchBtn = new JButton("Search");
    searchBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    searchBtn.setBackground(new Color(52, 152, 219));
    searchBtn.setForeground(Color.WHITE);
    searchBtn.setFocusPainted(false);
    searchBtn.setBorderPainted(false);
    searchBtn.addActionListener(e -> refreshLog());
    filterPanel.add(searchBtn);

    JButton exportBtn = new JButton("CSV");
    exportBtn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    exportBtn.setBackground(new Color(46, 204, 113));
    exportBtn.setForeground(Color.WHITE);
    exportBtn.setFocusPainted(false);
    exportBtn.setBorderPainted(false);
    exportBtn.addActionListener(e -> exportCSV());
    filterPanel.add(exportBtn);

    add(filterPanel, BorderLayout.NORTH);

    // Load operators for filter
    SwingUtilities.invokeLater(() -> {
      List<Operator> operators = operatorDAO.findAll();
      for (Operator op : operators) {
        operatorFilter.addItem(op.getName());
      }
    });
  }

  private void buildTable() {
    String[] columns = {"ID","Timestamp","Operator","Action","Entity ID","Notes"};
    tableModel = new DefaultTableModel(columns, 0) {
      @Override
      public boolean isCellEditable(int r, int c) { return false; }
    };

    auditTable = new JTable(tableModel);
    auditTable.setBackground(new Color(25, 29, 38));
    auditTable.setForeground(new Color(200, 210, 220));
    auditTable.setGridColor(new Color(40, 48, 60));
    auditTable.setSelectionBackground(new Color(44, 62, 80));
    auditTable.setRowHeight(26);
    auditTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    auditTable.getTableHeader().setBackground(new Color(35, 40, 55));
    auditTable.getTableHeader().setForeground(new Color(160, 175, 195));
    auditTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));

    auditTable.getColumnModel().getColumn(0).setPreferredWidth(50);
    auditTable.getColumnModel().getColumn(1).setPreferredWidth(140);
    auditTable.getColumnModel().getColumn(2).setPreferredWidth(90);
    auditTable.getColumnModel().getColumn(3).setPreferredWidth(130);
    auditTable.getColumnModel().getColumn(4).setPreferredWidth(60);
    auditTable.getColumnModel().getColumn(5).setPreferredWidth(250);

    JScrollPane scrollPane = new JScrollPane(auditTable);
    scrollPane.setBorder(BorderFactory.createEmptyBorder());
    scrollPane.getViewport().setBackground(new Color(25, 29, 38));
    add(scrollPane, BorderLayout.CENTER);
  }

  private void buildFooter() {
    JLabel footer = new JLabel("Records: 0");
    footer.setFont(new Font("Segoe UI", Font.PLAIN, 11));
    footer.setForeground(new Color(130, 145, 165));
    footer.setPreferredSize(new Dimension(0, 24));
    footer.setOpaque(true);
    footer.setBackground(new Color(28, 32, 42));
    add(footer, BorderLayout.SOUTH);
  }

  public void refreshLog() {
    SwingWorker<List<OperatorAction>, Void> worker = new SwingWorker<>() {
      @Override
      protected List<OperatorAction> doInBackground() {
        String operatorName = (String) operatorFilter.getSelectedItem();
        String actionType = (String) actionTypeFilter.getSelectedItem();

        Integer operatorId = null;
        if (operatorName != null && !operatorName.equals("All")) {
          Operator op = operatorDAO.findByName(operatorName);
          if (op != null) operatorId = op.getOperatorId();
        }

        String type = (actionType != null && !actionType.equals("All")) ? actionType : null;

        return actionDAO.findAll(
            sessionStartTime.minusSeconds(2), // Subtract a buffer to account for MySQL timestamp truncation
            LocalDateTime.now(),
            operatorId, type, 500
        );
      }

      @Override
      protected void done() {
        try {
          List<OperatorAction> actions = get();
          tableModel.setRowCount(0);

          for (OperatorAction a : actions) {
            tableModel.addRow(new Object[]{
              a.getActionId(),
              a.getActionTs().format(FORMATTER),
              a.getOperatorName(),
              a.getActionType(),
              a.getEntityId() != null ? a.getEntityId() :"-",
              a.getNotes() != null ? a.getNotes() :""
            });
          }

          Component footer = getComponent(2);
          if (footer instanceof JLabel) {
            ((JLabel) footer).setText("Records:"+ actions.size());
          }
        } catch (Exception ignored) {}
      }
    };
    worker.execute();
  }

  private void exportCSV() {
    JFileChooser chooser = new JFileChooser();
    chooser.setSelectedFile(new java.io.File("audit_log_"+
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) +".csv"));

    if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
      try (java.io.PrintWriter pw = new java.io.PrintWriter(chooser.getSelectedFile())) {
        // Header
        pw.println("ID,Timestamp,Operator,Action,EntityID,Notes");
        // Data
        for (int i = 0; i < tableModel.getRowCount(); i++) {
          StringBuilder sb = new StringBuilder();
          for (int j = 0; j < tableModel.getColumnCount(); j++) {
            if (j > 0) sb.append(",");
            Object val = tableModel.getValueAt(i, j);
            String str = val != null ? val.toString().replace(",",";") :"";
            sb.append("\"").append(str).append("\"");
          }
          pw.println(sb);
        }
        JOptionPane.showMessageDialog(this,"Exported"+ tableModel.getRowCount() +"records",
           "Export Complete", JOptionPane.INFORMATION_MESSAGE);
      } catch (Exception e) {
        JOptionPane.showMessageDialog(this,"Export failed:"+ e.getMessage(),
           "Error", JOptionPane.ERROR_MESSAGE);
      }
    }
  }

  private JLabel createLabel(String text) {
    JLabel label = new JLabel(text);
    label.setForeground(new Color(160, 175, 195));
    label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    return label;
  }
}
