package com.smartcity.grid.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Singleton database configuration using HikariCP connection pool.
 */
public class DatabaseConfig {
  private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);
  private static DatabaseConfig instance;
  private HikariDataSource dataSource;
  private Properties properties;

  private DatabaseConfig() {
    loadProperties();
    initializePool();
  }

  public static synchronized DatabaseConfig getInstance() {
    if (instance == null) {
      instance = new DatabaseConfig();
    }
    return instance;
  }

  private void loadProperties() {
    properties = new Properties();
    try (InputStream is = getClass().getClassLoader().getResourceAsStream("db.properties")) {
      if (is == null) {
        throw new RuntimeException("db.properties not found in classpath");
      }
      properties.load(is);
      log.info("Database properties loaded successfully");
    } catch (IOException e) {
      log.error("Failed to load db.properties", e);
      throw new RuntimeException("Failed to load db.properties", e);
    }
  }

  private void initializePool() {
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(properties.getProperty("db.url"));
    config.setUsername(properties.getProperty("db.user"));
    config.setPassword(properties.getProperty("db.password"));
    config.setMaximumPoolSize(Integer.parseInt(
        properties.getProperty("db.pool.size","10")));
    config.setMinimumIdle(Integer.parseInt(
        properties.getProperty("db.pool.minimum","2")));
    config.setConnectionTimeout(30000);
    config.setIdleTimeout(600000);
    config.setMaxLifetime(1800000);
    config.addDataSourceProperty("cachePrepStmts","true");
    config.addDataSourceProperty("prepStmtCacheSize","250");
    config.addDataSourceProperty("prepStmtCacheSqlLimit","2048");
    config.addDataSourceProperty("useServerPrepStmts","true");
    config.addDataSourceProperty("rewriteBatchedStatements","true");

    dataSource = new HikariDataSource(config);
    log.info("HikariCP connection pool initialized — max pool size: {}",
        config.getMaximumPoolSize());
  }

  public Connection getConnection() throws SQLException {
    return dataSource.getConnection();
  }

  public Properties getProperties() {
    return properties;
  }

  public String getProperty(String key, String defaultValue) {
    return properties.getProperty(key, defaultValue);
  }

  public int getIntProperty(String key, int defaultValue) {
    try {
      return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)));
    } catch (NumberFormatException e) {
      return defaultValue;
    }
  }

  public void shutdown() {
    if (dataSource != null && !dataSource.isClosed()) {
      dataSource.close();
      log.info("HikariCP connection pool shut down");
    }
  }

  public boolean isHealthy() {
    try (Connection conn = getConnection()) {
      return conn.isValid(2);
    } catch (SQLException e) {
      return false;
    }
  }
}
