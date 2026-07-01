package com.smartcity.grid.service;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.dao.ZoneLoadSummaryDAO;
import com.smartcity.grid.util.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Service that periodically aggregates meter readings into zone load summaries.
 */
public class LoadAggregationService {
  private static final Logger log = LoggerFactory.getLogger(LoadAggregationService.class);

  private final ZoneLoadSummaryDAO summaryDAO = new ZoneLoadSummaryDAO();
  private ScheduledExecutorService scheduler;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private int windowMinutes;
  private int intervalSeconds;
  private Runnable onAggregationComplete;

  public LoadAggregationService() {
    DatabaseConfig config = DatabaseConfig.getInstance();
    this.windowMinutes = config.getIntProperty("aggregation.window.minutes",
        Constants.DEFAULT_WINDOW_MINUTES);
    this.intervalSeconds = config.getIntProperty("aggregation.interval.seconds",
        Constants.DEFAULT_AGG_INTERVAL_SEC);
  }

  public void start() {
    if (running.get()) return;
    running.set(true);
    scheduler = Executors.newSingleThreadScheduledExecutor();

    scheduler.scheduleAtFixedRate(() -> {
      try {
        aggregate();
      } catch (Exception e) {
        log.error("Aggregation error", e);
      }
    }, 30, intervalSeconds, TimeUnit.SECONDS);

    log.info("Load aggregation started — window: {}min, interval: {}s",
        windowMinutes, intervalSeconds);
  }

  public void stop() {
    running.set(false);
    if (scheduler != null) {
      scheduler.shutdown();
      try { scheduler.awaitTermination(5, TimeUnit.SECONDS); }
      catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
    log.info("Load aggregation stopped");
  }

  public void aggregate() {
    summaryDAO.aggregateWindow(windowMinutes);
    log.debug("Aggregation completed for {}-minute window", windowMinutes);

    if (onAggregationComplete != null) {
      onAggregationComplete.run();
    }
  }

  /**
   * Force an immediate aggregation (for manual trigger).
   */
  public void aggregateNow() {
    CompletableFuture.runAsync(this::aggregate);
  }

  public boolean isRunning() { return running.get(); }

  public void setOnAggregationComplete(Runnable callback) {
    this.onAggregationComplete = callback;
  }
}
