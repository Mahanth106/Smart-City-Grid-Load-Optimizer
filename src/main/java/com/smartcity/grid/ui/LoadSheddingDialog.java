package com.smartcity.grid.ui;

import com.smartcity.grid.dao.LoadTransferPlanDAO;
import com.smartcity.grid.dao.OperatorActionDAO;
import com.smartcity.grid.model.LoadTransferPlan;
import com.smartcity.grid.model.Operator;
import com.smartcity.grid.model.OperatorAction;
import com.smartcity.grid.util.Constants;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Dialog for displaying and acting on load-shedding recommendations.
 */
public class LoadSheddingDialog extends JDialog {
  private final List<LoadTransferPlan> plans;
  private final Operator operator;
  private final LoadTransferPlanDAO planDAO = new LoadTransferPlanDAO();
  private final OperatorActionDAO actionDAO = new OperatorActionDAO();

  public LoadSheddingDialog(Frame parent, List<LoadTransferPlan> plans, Operator operator) {
    super(parent,"Load Shedding Recommendation", true);
    this.plans = plans;
    this.operator = operator;

    setSize(650, 450);
    setLocationRelativeTo(parent);
    setLayout(new BorderLayout(10, 10));
    getContentPane().setBackground(new Color(25, 29, 38));

    buildUI();
  }

  private void buildUI() {
    // Header
    JPanel headerPanel = new JPanel(new BorderLayout());
    headerPanel.setBackground(new Color(192, 57, 43));
    headerPanel.setBorder(BorderFactory.createEmptyBorder(12, 15, 12, 15));

    JLabel titleLabel = new JLabel("Load Shedding Required");
    titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
    titleLabel.setForeground(Color.WHITE);
    headerPanel.add(titleLabel, BorderLayout.WEST);

    if (!plans.isEmpty()) {
      JLabel fromLabel = new JLabel("Zone:"+ plans.get(0).getFromZoneName());
      fromLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
      fromLabel.setForeground(new Color(255, 200, 200));
      headerPanel.add(fromLabel, BorderLayout.EAST);
    }
    add(headerPanel, BorderLayout.NORTH);

    // Transfer table
    String[] columns = {"#","From Zone","To Zone","Transfer (kW)","Status"};
    DefaultTableModel model = new DefaultTableModel(columns, 0) {
      @Override
      public boolean isCellEditable(int r, int c) { return false; }
    };

    for (int i = 0; i < plans.size(); i++) {
      LoadTransferPlan p = plans.get(i);
      model.addRow(new Object[]{
        i + 1,
        p.getFromZoneName(),
        p.getToZoneName(),
        String.format("%.1f", p.getTransferKw()),
        p.getStatus()
      });
    }

    JTable table = new JTable(model);
    table.setBackground(new Color(30, 35, 48));
    table.setForeground(new Color(200, 210, 220));
    table.setGridColor(new Color(45, 55, 70));
    table.setSelectionBackground(new Color(44, 62, 80));
    table.setRowHeight(30);
    table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    table.getTableHeader().setBackground(new Color(35, 42, 58));
    table.getTableHeader().setForeground(new Color(160, 175, 195));
    table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

    JScrollPane scrollPane = new JScrollPane(table);
    scrollPane.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
    scrollPane.getViewport().setBackground(new Color(30, 35, 48));
    add(scrollPane, BorderLayout.CENTER);

    // Info label
    double totalTransfer = plans.stream().mapToDouble(LoadTransferPlan::getTransferKw).sum();
    JLabel infoLabel = new JLabel(String.format(
       "Total transfer: %.1f kW across %d zone(s)", totalTransfer, plans.size()));
    infoLabel.setFont(new Font("Segoe UI", Font.ITALIC, 12));
    infoLabel.setForeground(new Color(149, 165, 186));

    // Button panel
    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
    buttonPanel.setOpaque(false);

    JTextField notesField = new JTextField(20);
    notesField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
    notesField.setToolTipText("Add notes (optional)");
    buttonPanel.add(new JLabel("Notes:") {{ setForeground(new Color(160,175,195)); }});
    buttonPanel.add(notesField);

    JButton acceptBtn = createButton("Accept", new Color(46, 204, 113));
    JButton rejectBtn = createButton("Reject", new Color(231, 76, 60));
    JButton deferBtn = createButton("Defer", new Color(241, 196, 15));

    acceptBtn.addActionListener(e -> handleAction(Constants.STATUS_ACCEPTED, notesField.getText()));
    rejectBtn.addActionListener(e -> handleAction(Constants.STATUS_REJECTED, notesField.getText()));
    deferBtn.addActionListener(e -> dispose()); // Just close, plans remain PENDING

    if (operator != null && operator.canAction()) {
      buttonPanel.add(acceptBtn);
      buttonPanel.add(rejectBtn);
      buttonPanel.add(deferBtn);
    } else {
      JLabel readOnly = new JLabel("View only — insufficient permissions");
      readOnly.setForeground(new Color(241, 196, 15));
      buttonPanel.add(readOnly);
      JButton closeBtn = createButton("Close", new Color(100, 120, 140));
      closeBtn.addActionListener(e -> dispose());
      buttonPanel.add(closeBtn);
    }

    JPanel bottomPanel = new JPanel(new BorderLayout());
    bottomPanel.setOpaque(false);
    bottomPanel.add(infoLabel, BorderLayout.NORTH);
    bottomPanel.add(buttonPanel, BorderLayout.CENTER);
    add(bottomPanel, BorderLayout.SOUTH);
  }

  private void handleAction(String status, String notes) {
    if (operator == null) return;

    dispose(); // Close immediately to prevent UI blocking
    
    new Thread(() -> {
      for (LoadTransferPlan plan : plans) {
        planDAO.updateStatus(plan.getPlanId(), status, operator.getOperatorId(), notes);

        String actionType = status.equals(Constants.STATUS_ACCEPTED) ?
            Constants.ACTION_PLAN_ACCEPTED : Constants.ACTION_PLAN_REJECTED;

        actionDAO.logAction(new OperatorAction(
            operator.getOperatorId(), actionType, plan.getPlanId(),
            String.format("%s → %s: %.1f kW — %s. %s",
                plan.getFromZoneName(), plan.getToZoneName(),
                plan.getTransferKw(), status, notes)
        ));
      }

      SwingUtilities.invokeLater(() -> {
        JOptionPane.showMessageDialog(null,
            String.format("All %d plans %s successfully.", plans.size(), status.toLowerCase()),
           "Action Complete", JOptionPane.INFORMATION_MESSAGE);
      });
    }).start();
  }

  private JButton createButton(String text, Color bgColor) {
    JButton btn = new JButton(text);
    btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
    btn.setBackground(bgColor);
    btn.setForeground(Color.WHITE);
    btn.setFocusPainted(false);
    btn.setBorderPainted(false);
    btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    btn.setPreferredSize(new Dimension(100, 35));
    return btn;
  }
}
