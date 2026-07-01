package com.smartcity.grid.service;

import com.smartcity.grid.dao.OperatorDAO;
import com.smartcity.grid.dao.OperatorActionDAO;
import com.smartcity.grid.model.Operator;
import com.smartcity.grid.model.OperatorAction;
import com.smartcity.grid.util.Constants;
import com.smartcity.grid.util.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Authentication and session management service.
 */
public class AuthService {
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private final OperatorDAO operatorDAO = new OperatorDAO();
  private final OperatorActionDAO actionDAO = new OperatorActionDAO();
  private Operator currentOperator;

  /**
   * Authenticate an operator.
   * @return Operator on success, null on failure.
   */
  public Operator login(String username, String password) {
    Operator op = operatorDAO.findByName(username);

    if (op == null) {
      log.warn("Login failed: user '{}' not found", username);
      return null;
    }

    if (!PasswordHasher.verify(password, op.getPasswordHash())) {
      log.warn("Login failed: invalid password for '{}'", username);
      return null;
    }

    currentOperator = op;

    // Log the login action
    actionDAO.logAction(new OperatorAction(
        op.getOperatorId(), Constants.ACTION_LOGIN, null,
       "Login successful"
    ));

    log.info("Operator '{}' logged in (role: {})", op.getName(), op.getRole());
    return op;
  }

  /**
   * Log out the current operator.
   */
  public void logout() {
    if (currentOperator != null) {
      actionDAO.logAction(new OperatorAction(
          currentOperator.getOperatorId(), Constants.ACTION_LOGOUT, null,
         "Logout"
      ));
      log.info("Operator '{}' logged out", currentOperator.getName());
      currentOperator = null;
    }
  }

  /**
   * Log an operator action for audit trail.
   */
  public void logAction(String actionType, Long entityId, String notes) {
    if (currentOperator == null) return;

    actionDAO.logAction(new OperatorAction(
        currentOperator.getOperatorId(), actionType, entityId, notes
    ));
  }

  public Operator getCurrentOperator() {
    return currentOperator;
  }

  public boolean isLoggedIn() {
    return currentOperator != null;
  }

  public boolean canPerformAction() {
    return currentOperator != null && currentOperator.canAction();
  }

  public boolean isAdmin() {
    return currentOperator != null && currentOperator.isAdmin();
  }
}
