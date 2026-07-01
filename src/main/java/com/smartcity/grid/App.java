package com.smartcity.grid;

import com.formdev.flatlaf.FlatDarkLaf;
import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.service.AuthService;
import com.smartcity.grid.ui.MainFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;

/**
 * Application entry point for Smart City Utility Grid Load Optimizer.
 */
public class App {
  private static final Logger log = LoggerFactory.getLogger(App.class);

  public static void main(String[] args) {
    log.info("Starting Smart City Grid Load Optimizer...");

    // Set FlatLaf Dark look and feel
    try {
      UIManager.put("Button.arc", 8);
      UIManager.put("Component.arc", 8);
      UIManager.put("ProgressBar.arc", 8);
      UIManager.put("TextComponent.arc", 5);
      UIManager.put("ScrollBar.width", 10);
      UIManager.put("TabbedPane.showTabSeparators", true);
      UIManager.put("Table.showHorizontalLines", true);
      UIManager.put("Table.showVerticalLines", false);

      UIManager.put("Component.focusWidth", 2);
      UIManager.put("Component.innerFocusWidth", 1);
      UIManager.put("Button.arc", 8);
      UIManager.put("Component.arc", 8);
      UIManager.put("ProgressBar.arc", 8);
      UIManager.put("TextComponent.arc", 8);
      UIManager.put("Component.accentColor", new Color(0, 168, 255)); // Cyber Cyan
      UIManager.put("Component.focusColor", new Color(0, 168, 255, 100));
      FlatDarkLaf.setup();
      log.info("FlatLaf Dark theme applied");
    } catch (Exception e) {
      log.warn("Could not set FlatLaf, using system L&F", e);
      try {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
      } catch (Exception ex) {
        // Use default
      }
    }

    // Set default font
    setDefaultFont(new Font("Segoe UI", Font.PLAIN, 13));

    // Initialize database connection
    try {
      DatabaseConfig.getInstance();
      log.info("Database connection pool initialized");
    } catch (Exception e) {
      log.error("Failed to initialize database", e);
      JOptionPane.showMessageDialog(null,
         "Failed to connect to MySQL database.\n\n"+
         "Please ensure:\n"+
         "1. MySQL is running on localhost:3306\n"+
         "2. Database 'smart_city_grid' exists\n"+
         "3. Check src/main/resources/db.properties\n\n"+
         "Error:"+ e.getMessage(),
         "Database Connection Error",
          JOptionPane.ERROR_MESSAGE);
      System.exit(1);
    }

    // Launch UI on Event Dispatch Thread
    SwingUtilities.invokeLater(() -> {
      AuthService authService = new AuthService();
      MainFrame frame = new MainFrame(authService);
      frame.setVisible(true);
      log.info("Application UI launched");
    });
  }

  /**
   * Set a default font for all Swing components.
   */
  private static void setDefaultFont(Font font) {
    UIManager.put("defaultFont", font);
  }
}
