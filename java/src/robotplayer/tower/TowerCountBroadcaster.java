package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;
import robotplayer.common.UnitCounter;

import static robotplayer.tower.MessageConstants.*;

/**
 * Handles broadcasting count messages for towers.
 */
public class TowerCountBroadcaster {
    
    private final TowerQuotaManager quotaManager;
    
    public TowerCountBroadcaster(TowerQuotaManager quotaManager) {
        this.quotaManager = quotaManager;
    }
    
    /**
     * Get effective global count (handles negative values).
     * @param globalCount The global count value (may be negative)
     * @return The effective count (0 if negative, otherwise the count)
     */
    private int getEffectiveGlobalCount(int globalCount) {
        return globalCount >= 0 ? globalCount : 0;
    }
    
    /**
     * Calculate aggregated count from local and global counts.
     * @param localCount Local count from sensing
     * @param globalCount Global count from messages
     * @return Maximum of local and effective global count
     */
    private int calculateAggregatedCount(int localCount, int globalCount) {
        return Math.max(localCount, getEffectiveGlobalCount(globalCount));
    }
    
    /**
     * Safely broadcast a message, catching GameActionException specifically.
     * @param rc RobotController instance
     * @param messageValue Message value to broadcast
     * @param context Context description for logging
     * @param towerID ID of the tower
     * @param errorPrefix Prefix for error logging
     */
    private void safeBroadcast(RobotController rc, int messageValue, String context, 
                               int towerID, String errorPrefix) {
        try {
            rc.broadcastMessage(messageValue);
        } catch (GameActionException e) {
            System.out.println("[" + errorPrefix + "] Tower #" + towerID + 
                             " failed to broadcast " + context + ": " + e.getMessage());
        }
    }
    
    /**
     * Broadcast unit count (Splasher or Mopper) periodically for coordination.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @param messageBase Base message value (4000 for Splasher, 5000 for Mopper)
     * @param localCount Local count from quota manager
     * @param globalCount Global count from RobotPlayer
     * @param countTypeName Type name for logging (e.g., "SPLASHER", "MOPPER")
     */
    private void broadcastUnitCount(RobotController rc, int towerID, int roundNum, 
                                   int messageBase, int localCount, int globalCount, 
                                   String countTypeName) throws GameActionException {
        int localTowerCount = UnitCounter.countNearbyTowers(rc);
        int effectiveGlobalCount = getEffectiveGlobalCount(globalCount);
        int aggregatedCount = calculateAggregatedCount(localCount, globalCount);
        int messageValue = messageBase + aggregatedCount;
        
        // Only broadcast if we have a meaningful count to share
        if (aggregatedCount > 0 || localTowerCount > 0) {
            // Broadcast to nearby towers who can relay it
            sendToNearbyTowers(rc, messageValue);
            
            // Also broadcast globally if we have significant updates
            if (aggregatedCount > effectiveGlobalCount) {
                safeBroadcast(rc, messageValue, countTypeName + " count", towerID, countTypeName + "_COUNT");
                System.out.println("[" + countTypeName + "_COUNT] Tower #" + towerID + 
                                 " broadcasted " + countTypeName + " count: " + aggregatedCount + 
                                 " (local: " + localCount + ") at round " + roundNum);
            }
        }
    }
    
    /**
     * Broadcast Splasher count periodically for coordination.
     * Uses message values 4000-4999 to encode Splasher count (4000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastSplasherCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        int localCount = UnitCounter.countNearbySplashers(rc);
        broadcastUnitCount(rc, towerID, roundNum, SPLASHER_BASE, localCount, 
                          RobotPlayer.globalSplasherCount, "SPLASHER");
    }

    /**
     * Broadcast Mopper count periodically for coordination.
     * Uses message values 5000-5999 to encode Mopper count (5000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastMopperCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        int localCount = UnitCounter.countNearbyMoppers(rc);
        broadcastUnitCount(rc, towerID, roundNum, MOPPER_BASE, localCount, 
                          RobotPlayer.globalMopperCount, "MOPPER");
    }

    /**
     * Send message to nearby towers.
     * @param rc RobotController instance
     * @param messageValue Message value to send
     */
    public void sendToNearbyTowers(RobotController rc, int messageValue) throws GameActionException {
        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyTowers != null) {
            for (RobotInfo tower : nearbyTowers) {
                if (tower != null && tower.location != null && rc.canSendMessage(tower.location, messageValue)) {
                    rc.sendMessage(tower.location, messageValue);
                }
            }
        }
    }

    /**
     * Determine if a tower count should be broadcast.
     * Broadcasts occur on round 0, when counts match initial state, or when aggregated count increases.
     * @param roundNum Current round number
     * @param aggregatedCount Aggregated count
     * @param globalCount Global count for comparison
     * @param initialCount Initial count for this tower type (1 for Money/Paint, 0 for Defense)
     * @return true if should broadcast
     */
    public boolean shouldBroadcast(int roundNum, int aggregatedCount, int globalCount, int initialCount) {
        // Broadcast on round 0
        if (roundNum == 0) {
            return true;
        }
        
        // Broadcast when counts match initial state (for initial propagation)
        if (aggregatedCount == initialCount && globalCount == initialCount) {
            return true;
        }
        
        // Broadcast when aggregated count is greater than global count (significant update)
        int effectiveGlobalCount = getEffectiveGlobalCount(globalCount);
        return aggregatedCount > effectiveGlobalCount;
    }

    /**
     * Broadcast a single tower count type.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @param messageValue Message value to broadcast
     * @param aggregatedCount Aggregated count to broadcast
     * @param localCount Local count for logging
     * @param globalCount Global count for comparison
     * @param minValue Minimum valid message value
     * @param maxValue Maximum valid message value
     * @param towerTypeName Name of tower type for logging
     * @param initialCount Initial count for this tower type (1 for Money/Paint, 0 for Defense)
     */
    public void broadcastSingleTowerCount(RobotController rc, int towerID, int roundNum, int messageValue, 
                                                  int aggregatedCount, int localCount, int globalCount, 
                                                  int minValue, int maxValue, String towerTypeName, int initialCount) throws GameActionException {
        sendToNearbyTowers(rc, messageValue);
        
        if (messageValue >= minValue && messageValue < maxValue) {
            if (shouldBroadcast(roundNum, aggregatedCount, globalCount, initialCount)) {
                safeBroadcast(rc, messageValue, towerTypeName + " Tower count", towerID, "TOWER_COUNT");
                System.out.println("[TOWER_COUNT] Tower #" + towerID + " broadcasted " + towerTypeName + " Tower count: " + aggregatedCount + " (local: " + localCount + ") at round " + roundNum);
            }
        }
    }

    /**
     * Broadcast tower counts (Money, Paint, Defense) periodically for coordination.
     * Uses message values 6000-6999 for Money, 7000-7999 for Paint, 8000-8999 for Defense.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastTowerCounts(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local tower counts periodically for coordination
        int localMoneyTowerCount = UnitCounter.countNearbyMoneyTowers(rc);
        int localPaintTowerCount = UnitCounter.countNearbyPaintTowers(rc);
        int localDefenseTowerCount = UnitCounter.countNearbyDefenseTowers(rc);
        
        // Aggregate: local counts + estimates from global counts
        int aggregatedMoneyCount = calculateAggregatedCount(localMoneyTowerCount, RobotPlayer.globalMoneyTowerCount);
        int aggregatedPaintCount = calculateAggregatedCount(localPaintTowerCount, RobotPlayer.globalPaintTowerCount);
        int aggregatedDefenseCount = calculateAggregatedCount(localDefenseTowerCount, RobotPlayer.globalDefenseTowerCount);
        
        int moneyTowerMessageValue = MONEY_TOWER_BASE + aggregatedMoneyCount;
        int paintTowerMessageValue = PAINT_TOWER_BASE + aggregatedPaintCount;
        int defenseTowerMessageValue = DEFENSE_TOWER_BASE + aggregatedDefenseCount;
        
        // Broadcast Money Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, moneyTowerMessageValue, aggregatedMoneyCount, 
                                 localMoneyTowerCount, RobotPlayer.globalMoneyTowerCount, 
                                 MONEY_TOWER_MIN, MONEY_TOWER_MAX, "Money", 1);
        
        // Broadcast Paint Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, paintTowerMessageValue, aggregatedPaintCount, 
                                 localPaintTowerCount, RobotPlayer.globalPaintTowerCount, 
                                 PAINT_TOWER_MIN, PAINT_TOWER_MAX, "Paint", 1);
        
        // Broadcast Defense Tower count (initial count = 0)
        broadcastSingleTowerCount(rc, towerID, roundNum, defenseTowerMessageValue, aggregatedDefenseCount, 
                                 localDefenseTowerCount, RobotPlayer.globalDefenseTowerCount, 
                                 DEFENSE_TOWER_MIN, DEFENSE_TOWER_MAX, "Defense", 0);
    }
}

