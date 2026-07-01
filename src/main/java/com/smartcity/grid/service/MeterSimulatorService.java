package com.smartcity.grid.service;

import com.smartcity.grid.config.DatabaseConfig;
import com.smartcity.grid.dao.MeterDAO;
import com.smartcity.grid.dao.MeterReadingDAO;
import com.smartcity.grid.model.Meter;
import com.smartcity.grid.model.MeterReading;
import com.smartcity.grid.util.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * Multi-threaded meter reading simulator.
 * Generates realistic readings for 10,000 meters using ExecutorService.
 */
public class MeterSimulatorService {
  private static final Logger log = LoggerFactory.getLogger(MeterSimulatorService.class);

  private static LocalDateTime lastStartTime = null;

  public static LocalDateTime getLastStartTime() {
    return lastStartTime;
  }

  private final MeterDAO meterDAO = new MeterDAO();
  private final MeterReadingDAO readingDAO = new MeterReadingDAO();
  private ExecutorService executor;
  private ScheduledExecutorService scheduler;
  private final AtomicBoolean running = new AtomicBoolean(false);
  private final AtomicLong totalReadingsGenerated = new AtomicLong(0);
  private final AtomicLong currentBatchCount = new AtomicLong(0);

  private int threadCount;
  private int batchSize;
  private int intervalSeconds;
  private Consumer<SimulatorStats> statsCallback;
  private double speedMultiplier = 1.0;
  private int targetZoneId1 = -1;
  private int targetZoneId2 = -1; // Two zones for sequential demonstration overloads

  public MeterSimulatorService() {
    DatabaseConfig config = DatabaseConfig.getInstance();
    this.threadCount = config.getIntProperty("simulator.thread.count", Constants.DEFAULT_THREAD_COUNT);
    this.batchSize = config.getIntProperty("simulator.batch.size", Constants.DEFAULT_BATCH_SIZE);
    this.intervalSeconds = config.getIntProperty("simulator.interval.seconds", Constants.DEFAULT_SIM_INTERVAL_SEC);
  }

  /**
   * Start the simulator. Generates readings periodically.
   */
  public void start() {
    if (running.get()) {
      log.warn("Simulator already running");
      return;
    }

    running.set(true);
    lastStartTime = LocalDateTime.now();

    // Target zones picked only from IDs 1, 2, 4, 5 to leave 3 and 6 as "Balanced"
    Integer[] targetPool = {1, 2, 4, 5};
    java.util.Collections.shuffle(java.util.Arrays.asList(targetPool));
    targetZoneId1 = targetPool[0];
    targetZoneId2 = targetPool[1];
    
    log.info("Simulator session targets: Trigger 1 -> Zone-{}, Trigger 2 -> Zone-{}, Balanced -> Zone-3, Zone-6", 
        targetZoneId1, targetZoneId2);

    executor = Executors.newFixedThreadPool(threadCount);
    scheduler = Executors.newSingleThreadScheduledExecutor();

    int interval = Math.max(1, (int) (intervalSeconds / speedMultiplier));

    scheduler.scheduleAtFixedRate(() -> {
      if (running.get()) {
        try {
          generateBatch();
        } catch (Exception e) {
          log.error("Error in simulator batch", e);
        }
      }
    }, 0, interval, TimeUnit.SECONDS);

    log.info("Meter simulator started — {} threads, interval: {}s, speed: {}x",
        threadCount, interval, speedMultiplier);
  }

  /**
   * Stop the simulator gracefully.
   */
  public void stop() {
    running.set(false);

    // Shutdown executors without blocking the UI thread waiting for termination
    if (scheduler != null) {
      scheduler.shutdown();
    }
    if (executor != null) {
      executor.shutdown();
    }
    log.info("Meter simulator stopped. Total readings: {}", totalReadingsGenerated.get());
  }

  /**
   * Generate one batch of readings across all meters using multiple threads.
   */
  private void generateBatch() {
    List<Meter> allMeters = meterDAO.findAll();
    if (allMeters.isEmpty()) {
      log.warn("No meters found in database");
      return;
    }

    // Split meters across threads
    int chunkSize = (allMeters.size() + threadCount - 1) / threadCount;
    List<Future<Integer>> futures = new ArrayList<>();
    LocalDateTime now = LocalDateTime.now();

    for (int t = 0; t < threadCount; t++) {
      int start = t * chunkSize;
      int end = Math.min(start + chunkSize, allMeters.size());
      if (start >= allMeters.size())
        break;

      List<Meter> chunk = allMeters.subList(start, end);
      futures.add(executor.submit(new SimulatorTask(chunk, now)));
    }

    // Collect results
    int batchTotal = 0;
    for (Future<Integer> f : futures) {
      try {
        batchTotal += f.get(30, TimeUnit.SECONDS);
      } catch (Exception e) {
        log.error("Simulator task failed", e);
      }
    }

    totalReadingsGenerated.addAndGet(batchTotal);
    currentBatchCount.incrementAndGet();

    // Notify callback
    if (statsCallback != null) {
      statsCallback.accept(new SimulatorStats(
          totalReadingsGenerated.get(),
          currentBatchCount.get(),
          batchTotal,
          allMeters.size(),
          running.get()));
    }

    log.debug("Batch #{}: {} readings generated", currentBatchCount.get(), batchTotal);
  }

  /**
   * Callable task that generates readings for a subset of meters.
   */
  private class SimulatorTask implements Callable<Integer> {
    private final List<Meter> meters;
    private final LocalDateTime timestamp;
    private final Random random = new Random();

    SimulatorTask(List<Meter> meters, LocalDateTime timestamp) {
      this.meters = meters;
      this.timestamp = timestamp;
    }

    @Override
    public Integer call() {
      List<MeterReading> readings = new ArrayList<>();

      for (Meter m : meters) {
        double reading = generateReading(m);
        readings.add(new MeterReading(m.getMeterId(), reading, timestamp));
      }

      return readingDAO.batchInsert(readings, batchSize);
    }

    /**
     * Generate a realistic reading based on consumer type and time-of-day.
     */
    private double generateReading(Meter meter) {
      double baseLoad = meter.getRatedLoadKw();
      int hour = timestamp.getHour();
      double timeMultiplier = getTimeOfDayMultiplier(hour, meter.getConsumerType());
      double noise = 0.85 + (random.nextDouble() * 0.30);
      double reading = baseLoad * timeMultiplier * noise;
      
      // BALANCED ZONE LOGIC:
      // Zone 3 and 6 are kept at ~30-45% load to be easy targets for load shifting
      if (meter.getZoneId() == 3 || meter.getZoneId() == 6) {
          reading *= 0.45;
      }

      // SEQUENTIAL DEMO LOGIC:
      // Trigger 1 (Zone 1) hits overload at Batch #2 (30s)
      // Trigger 2 (Zone 2) hits overload at Batch #8 (120s)
      long currentBatch = currentBatchCount.get();

      if (meter.getZoneId() == targetZoneId1) {
        if (currentBatch >= 2 && currentBatch < 8) {
          reading = baseLoad * 1.8; // First wave at 30s (Batch #3)
        }
      } else if (meter.getZoneId() == targetZoneId2) {
        if (currentBatch >= 8) {
          reading = baseLoad * 1.8; // Second wave
        } else if (currentBatch == 7) {
          reading = baseLoad * 1.4;
        }
      }

      // GLOBAL CAP: Limit load to max of 155% of base load for the demonstration!
      double maxAllowed = baseLoad * 1.55;
      if (reading > maxAllowed) {
        reading = maxAllowed;
      }

      // Ensure non-negative and non-zero (demo floor)
      return Math.max(0.01, Math.round(reading * 100.0) / 100.0);
    }

    /**
     * Realistic time-of-day consumption curve by consumer type.
     */
    private double getTimeOfDayMultiplier(int hour, String consumerType) {
      return switch (consumerType) {
        case "RESIDENTIAL" -> {
          // Peaks at 7-9 AM and 6-10 PM
          if (hour >= 6 && hour <= 9)
            yield 0.7 + 0.3 * Math.sin((hour - 6) * Math.PI / 3);
          else if (hour >= 17 && hour <= 22)
            yield 0.8 + 0.2 * Math.sin((hour - 17) * Math.PI / 5);
          else if (hour >= 0 && hour <= 5)
            yield 0.15 + random.nextDouble() * 0.1;
          else
            yield 0.3 + random.nextDouble() * 0.2;
        }
        case "COMMERCIAL" -> {
          // Peaks during business hours 9 AM - 6 PM
          if (hour >= 9 && hour <= 18)
            yield 0.7 + 0.3 * Math.sin((hour - 9) * Math.PI / 9);
          else if (hour >= 7 && hour <= 8)
            yield 0.3 + (hour - 7) * 0.2;
          else
            yield 0.1 + random.nextDouble() * 0.1;
        }
        case "INDUSTRIAL" -> {
          // Relatively flat with slight daytime peak (3-shift operations)
          if (hour >= 8 && hour <= 20)
            yield 0.75 + 0.15 * Math.sin((hour - 8) * Math.PI / 12);
          else
            yield 0.5 + random.nextDouble() * 0.1;
        }
        default -> 0.5;
      };
    }
  }

  // --- Getters & Setters ---

  public boolean isRunning() {
    return running.get();
  }

  public long getTotalReadings() {
    return totalReadingsGenerated.get();
  }

  public long getBatchCount() {
    return currentBatchCount.get();
  }

  public void setSpeedMultiplier(double multiplier) {
    this.speedMultiplier = Math.max(0.1, Math.min(10.0, multiplier));
  }

  public void setStatsCallback(Consumer<SimulatorStats> callback) {
    this.statsCallback = callback;
  }

  /**
   * Stats record passed to UI callback.
   */
  public record SimulatorStats(
      long totalReadings,
      long batchCount,
      int lastBatchSize,
      int totalMeters,
      boolean running) {
  }
}
