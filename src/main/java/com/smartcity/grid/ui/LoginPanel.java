package com.smartcity.grid.ui;

import com.smartcity.grid.service.AuthService;
import com.smartcity.grid.model.Operator;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

/**
 * Login panel with modern aesthetic glassmorphism UI.
 */
public class LoginPanel extends JPanel {
  private final JTextField usernameField;
  private final JPasswordField passwordField;
  private final JButton loginButton;
  private final JLabel statusLabel;
  private final AuthService authService;
  private Consumer<Operator> onLoginSuccess;

  public LoginPanel(AuthService authService) {
    this.authService = authService;
    setLayout(new GridBagLayout());
    setOpaque(false);

    // Create the glass card
    JPanel card = new JPanel() {
      @Override
      protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(new Color(25, 32, 45, 200)); // Dark semi-transparent
        g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 25, 25);
        g2d.setColor(new Color(255, 255, 255, 40)); // Subtle border glow
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 25, 25);
        g2d.dispose();
      }
    };
    card.setOpaque(false);
    card.setLayout(new GridBagLayout());
    card.setBorder(new EmptyBorder(40, 50, 40, 50));

    GridBagConstraints gbc = new GridBagConstraints();
    gbc.insets = new Insets(5, 5, 5, 5);
    gbc.fill = GridBagConstraints.HORIZONTAL;
    gbc.gridx = 0;

    // Title
    JLabel titleLabel = new JLabel("Smart City Grid");
    titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 38));
    titleLabel.setForeground(new Color(52, 152, 219));
    titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
    gbc.gridy = 0;
    card.add(titleLabel, gbc);

    JLabel subtitleLabel = new JLabel("Utility Load Optimizer");
    subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 18));
    subtitleLabel.setForeground(new Color(149, 165, 186));
    subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);
    gbc.gridy = 1;
    gbc.insets = new Insets(0, 5, 25, 5);
    card.add(subtitleLabel, gbc);

    // Username
    gbc.gridy = 2;
    gbc.insets = new Insets(5, 5, 5, 5);
    JLabel userLabel = new JLabel("Username");
    userLabel.setForeground(new Color(180, 190, 200));
    userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    card.add(userLabel, gbc);

    gbc.gridy = 3;
    gbc.insets = new Insets(0, 5, 15, 5);
    usernameField = createStyledTextField();
    card.add(usernameField, gbc);

    // Password
    gbc.gridy = 4;
    gbc.insets = new Insets(5, 5, 5, 5);
    JLabel passLabel = new JLabel("Password");
    passLabel.setForeground(new Color(180, 190, 200));
    passLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
    card.add(passLabel, gbc);

    gbc.gridy = 5;
    gbc.insets = new Insets(0, 5, 25, 5);
    passwordField = createStyledPasswordField();
    card.add(passwordField, gbc);

    // Login button
    gbc.gridy = 6;
    gbc.insets = new Insets(10, 5, 5, 5);
    loginButton = new JButton("Login →");
    loginButton.setFont(new Font("Segoe UI", Font.BOLD, 16));
    loginButton.setBackground(new Color(52, 152, 219));
    loginButton.setForeground(Color.WHITE);
    loginButton.setFocusPainted(false);
    loginButton.setBorderPainted(false);
    loginButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
    loginButton.setPreferredSize(new Dimension(280, 45));
    
    // Add hover effect
    loginButton.addMouseListener(new java.awt.event.MouseAdapter() {
        public void mouseEntered(java.awt.event.MouseEvent evt) {
            loginButton.setBackground(new Color(41, 128, 185));
        }
        public void mouseExited(java.awt.event.MouseEvent evt) {
            loginButton.setBackground(new Color(52, 152, 219));
        }
    });
    
    card.add(loginButton, gbc);

    // Status label
    gbc.gridy = 7;
    gbc.insets = new Insets(15, 5, 5, 5);
    statusLabel = new JLabel("");
    statusLabel.setForeground(new Color(231, 76, 60));
    statusLabel.setFont(new Font("Segoe UI", Font.ITALIC, 13));
    statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
    statusLabel.setPreferredSize(new Dimension(280, 20));
    card.add(statusLabel, gbc);

    add(card);

    // Actions
    loginButton.addActionListener(e -> doLogin());
    passwordField.addKeyListener(new KeyAdapter() {
      @Override
      public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) doLogin();
      }
    });

    usernameField.addKeyListener(new KeyAdapter() {
      @Override
      public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_ENTER) passwordField.requestFocusInWindow();
      }
    });

    SwingUtilities.invokeLater(usernameField::requestFocusInWindow);
  }

  private JTextField createStyledTextField() {
    JTextField field = new JTextField(15) {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(new Color(15, 20, 28, 150));
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            super.paintComponent(g);
            g2d.dispose();
        }
    };
    field.setFont(new Font("Segoe UI", Font.PLAIN, 16));
    field.setForeground(Color.WHITE);
    field.setCaretColor(Color.WHITE);
    field.setOpaque(false);
    field.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
    return field;
  }

  private JPasswordField createStyledPasswordField() {
    JPasswordField field = new JPasswordField(15) {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2d = (Graphics2D) g.create();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(new Color(15, 20, 28, 150));
            g2d.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            super.paintComponent(g);
            g2d.dispose();
        }
    };
    field.setFont(new Font("Segoe UI", Font.PLAIN, 16));
    field.setForeground(Color.WHITE);
    field.setCaretColor(Color.WHITE);
    field.setOpaque(false);
    field.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
    return field;
  }

  @Override
  protected void paintComponent(Graphics g) {
    super.paintComponent(g);
    Graphics2D g2d = (Graphics2D) g;
    g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

    // Aesthetic vibrant gradient background
    GradientPaint bg = new GradientPaint(0, 0, new Color(15, 25, 45), 
                                         getWidth(), getHeight(), new Color(40, 20, 60));
    g2d.setPaint(bg);
    g2d.fillRect(0, 0, getWidth(), getHeight());
    
    // Abstract circles for aesthetics
    g2d.setColor(new Color(52, 152, 219, 30));
    g2d.fillOval(-100, -100, 400, 400);
    
    g2d.setColor(new Color(231, 76, 60, 20));
    g2d.fillOval(getWidth() - 300, getHeight() - 200, 500, 500);
  }

  private void doLogin() {
    String username = usernameField.getText().trim();
    String password = new String(passwordField.getPassword());

    if (username.isEmpty() || password.isEmpty()) {
      statusLabel.setText("Please enter both username and password");
      return;
    }

    loginButton.setEnabled(false);
    statusLabel.setText("Authenticating...");
    statusLabel.setForeground(new Color(241, 196, 15));

    SwingWorker<Operator, Void> worker = new SwingWorker<>() {
      @Override
      protected Operator doInBackground() {
        return authService.login(username, password);
      }

      @Override
      protected void done() {
        try {
          Operator op = get();
          if (op != null) {
            statusLabel.setText("Welcome," + op.getName() + "!");
            statusLabel.setForeground(new Color(46, 204, 113));
            if (onLoginSuccess != null) onLoginSuccess.accept(op);
          } else {
            statusLabel.setText("Invalid username or password");
            statusLabel.setForeground(new Color(231, 76, 60));
            passwordField.setText("");
            passwordField.requestFocusInWindow();
          }
        } catch (Exception ex) {
          statusLabel.setText("Connection error");
          statusLabel.setForeground(new Color(231, 76, 60));
        }
        loginButton.setEnabled(true);
      }
    };
    worker.execute();
  }

  public void setOnLoginSuccess(Consumer<Operator> callback) {
    this.onLoginSuccess = callback;
  }
}
