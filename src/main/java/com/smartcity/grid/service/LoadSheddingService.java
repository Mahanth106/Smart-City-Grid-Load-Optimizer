package com.smartcity.grid.service;

import com.smartcity.grid.dao.LoadTransferPlanDAO;
import com.smartcity.grid.dao.ZoneDAO;
import com.smartcity.grid.dao.ZoneLoadSummaryDAO;
import com.smartcity.grid.model.LoadTransferPlan;
import com.smartcity.grid.model.Zone;
import com.smartcity.grid.model.ZoneLoadSummary;
import com.smartcity.grid.util.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.function.Consumer;

/**
 * Load-shedding recommendation engine.
 * When a zone exceeds 90% capacity, queries neighbors for spare capacity
 * and generates load transfer plans.
 */
public class LoadSheddingService {
  private static final Logger log = LoggerFactory.getLogger(LoadSheddingService.class);

  private final ZoneDAO zoneDAO = new ZoneDAO();
  private final ZoneLoadSummaryDAO summaryDAO = new ZoneLoadSummaryDAO();
  private final LoadTransferPlanDAO planDAO = new LoadTransferPlanDAO();
  private Consumer<List<LoadTransferPlan>> recommendationCallback;

  /**
   * Check all zones and generate load-shedding recommendations.
   */
  public List<LoadTransferPlan> generateRecommendations() {
    List<LoadTransferPlan> allPlans = new ArrayList<>();
    
    // Fetches effective load including already accepted load transfers
    List<Zone> zones = zoneDAO.findAllWithSummaryLoad();

    // Expire old pending plans first
    planDAO.expireOldPlans(Constants.PLAN_EXPIRY_MINUTES);

    for (Zone zone : zones) {
      double loadFraction = zone.getLoadPercentage();

      if (loadFraction >= Constants.THRESHOLD_NEAR_OVERLOAD) {
        List<LoadTransferPlan> plans = recommendForZone(zone, zones);
        allPlans.addAll(plans);
      }
    }

    if (!allPlans.isEmpty()) {
      log.info("Generated {} load transfer recommendations", allPlans.size());
      if (recommendationCallback != null) {
        recommendationCallback.accept(allPlans);
      }
    }

    return allPlans;
  }

  /**
   * Generate transfer recommendations for an overloaded zone.
   */
  private List<LoadTransferPlan> recommendForZone(Zone overloadedZone, List<Zone> allZones) {
    List<LoadTransferPlan> plans = new ArrayList<>();

    // Calculate excess load above target (85% of capacity)
    double targetLoad = overloadedZone.getRatedCapacityKw() * Constants.SHEDDING_TARGET_FRACTION;
    double excessKw = overloadedZone.getCurrentLoadKw() - targetLoad;

    if (excessKw <= 0) return plans;

    // Find candidate zones with spare capacity
    // Reverted: Allow load switching between ANY available zones
    List<Zone> candidates = new ArrayList<>();
    
    for (Zone z : allZones) {
      if (z.getZoneId() == overloadedZone.getZoneId()) continue;
      
      // Look for any zone with emergency spare capacity (< 95%)
      double spareCapacity = z.getRatedCapacityKw() * 0.95 - z.getCurrentLoadKw();
      if (spareCapacity > 0) {
        candidates.add(z);
      }
    }

    // Sort candidates by current load percentage (ascending) to shift load to the emptiest zones first
    candidates.sort(Comparator.comparingDouble(Zone::getLoadPercentage));

    // Greedily assign excess load to candidates
    double remaining = excessKw;
    for (Zone candidate : candidates) {
      if (remaining <= 0) break;

      double spareCapacity = candidate.getRatedCapacityKw() * 0.95 - candidate.getCurrentLoadKw();
      double transfer = Math.min(remaining, spareCapacity);

      if (transfer > 0) {
        LoadTransferPlan plan = new LoadTransferPlan(
            overloadedZone.getZoneId(),
            candidate.getZoneId(),
            Math.round(transfer * 100.0) / 100.0
        );
        plan.setFromZoneName(overloadedZone.getZoneName());
        plan.setToZoneName(candidate.getZoneName());

        long planId = planDAO.createPlan(plan);
        if (planId > 0) {
          plans.add(plan);
          remaining -= transfer;
        }
      }
    }

    if (remaining > 0) {
      log.warn("Could not fully distribute excess load for {} — {} kW remaining",
          overloadedZone.getZoneName(), String.format("%.1f", remaining));
    }

    return plans;
  }

  public void setRecommendationCallback(Consumer<List<LoadTransferPlan>> callback) {
    this.recommendationCallback = callback;
  }

  public List<LoadTransferPlan> getPendingPlans() {
    return planDAO.findPending();
  }
}
