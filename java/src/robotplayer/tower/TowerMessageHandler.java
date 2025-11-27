package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Handles message processing and broadcasting for towers.
 */
public class TowerMessageHandler {
    
    /**
     * Message range configuration for count updates.
     * Format: {min, max, base} for each range
     */
    private static final int[][] COUNT_UPDATE_RANGES = {
        {4000, 5000, 4000},  // Splasher: min, max, base
        {5000, 6000, 5000},  // Mopper: min, max, base
        {6000, 7000, 6000},  // Money Tower: min, max, base
        {7000, 8000, 7000},  // Paint Tower: min, max, base
        {8000, 9000, 8000}   // Defense Tower: min, max, base
    };

    /**
     * Global count type names for count updates.
     */
    private static final String[] COUNT_TYPE_NAMES = {
        "SPLASHER", "MOPPER", "TOWER", "TOWER", "TOWER"
    };
    
    private final TowerQuotaManager quotaManager;
    
    public TowerMessageHandler(TowerQuotaManager quotaManager) {
        this.quotaManager = quotaManager;
    }
    
    /**
     * Handle new tower broadcast for Level 1 towers.
     * Broadcasts tower type count immediately to propagate the update to all towers.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void handleNewTowerBroadcast(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // New Tower Self-Broadcast: If this is a newly built tower (Level 1) and we haven't broadcasted yet,
        // broadcast our type count immediately to propagate the update to all towers
        // This ensures newly built towers immediately inform all other towers of their existence
        if (!RobotPlayer.hasBroadcastedTowerType) {
            UnitType towerType = rc.getType();
            int towerCountMessageValue = -1;
            boolean isNewTower = false;
            
            // Check if this is a Level 1 tower (newly built, not starting tower)
            if (towerType == UnitType.LEVEL_ONE_MONEY_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                // Use max to ensure we don't go below 1 (starting state)
                int currentMoneyCount = Math.max(RobotPlayer.globalMoneyTowerCount, 1);
                towerCountMessageValue = 6000 + (currentMoneyCount + 1);
            } else if (towerType == UnitType.LEVEL_ONE_PAINT_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                // Use max to ensure we don't go below 1 (starting state)
                int currentPaintCount = Math.max(RobotPlayer.globalPaintTowerCount, 1);
                towerCountMessageValue = 7000 + (currentPaintCount + 1);
            } else if (towerType == UnitType.LEVEL_ONE_DEFENSE_TOWER) {
                isNewTower = true;
                // Get current count and add 1 for broadcast (this tower is now part of the count)
                int currentDefenseCount = Math.max(RobotPlayer.globalDefenseTowerCount, 0);
                towerCountMessageValue = 8000 + (currentDefenseCount + 1);
            }
            
            // Broadcast if this is a newly built tower
            if (isNewTower && towerCountMessageValue >= 6000 && towerCountMessageValue < 9000) {
                try {
                    rc.broadcastMessage(towerCountMessageValue);
                    RobotPlayer.hasBroadcastedTowerType = true;
                    System.out.println("[TOWER_SELF_BROADCAST] Tower #" + towerID + " (newly built " + towerType + ") broadcasted type count update (value: " + towerCountMessageValue + ") at round " + roundNum);
                } catch (Exception e) {
                    System.out.println("[TOWER_SELF_BROADCAST] Tower #" + towerID + " failed to broadcast type count: " + e.getMessage());
                }
            } else {
                // Not a newly built tower (Level 2 or 3 starting tower) - mark as broadcasted to skip check
                RobotPlayer.hasBroadcastedTowerType = true;
            }
        }
    }

    /**
     * Handle SAVE_CHIPS message (1111).
     * @param rc RobotController instance
     */
    public void handleSaveChipsMessage(RobotController rc) {
        if (!RobotPlayer.savingChips) {
            RobotPlayer.savingChips = true;
            try {
                rc.broadcastMessage(1111);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Handle STOP_SAVING message (2222).
     */
    public void handleStopSavingMessage() {
        if (RobotPlayer.savingChips) {
            RobotPlayer.savingChips = false;
        }
    }

    /**
     * Handle TOWER_BUILT message (3333).
     * @param rc RobotController instance
     * @param roundNum Current round number
     */
    public void handleTowerBuiltMessage(RobotController rc, int roundNum) {
        int currentChipsForTowerBuilt = rc.getChips();
        boolean shouldRelay = (RobotPlayer.lastTowerBuiltRound != roundNum);
        
        if (RobotPlayer.savingChips) {
            RobotPlayer.savingChips = false;
        }
        
        if (shouldRelay) {
            try {
                rc.broadcastMessage(3333);
                RobotPlayer.lastTowerBuiltRound = roundNum;
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
        
        if (currentChipsForTowerBuilt >= 1000) {
            try {
                rc.broadcastMessage(2222);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Handle control messages (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
     * @param rc RobotController instance
     * @param msgValue Message value
     * @param roundNum Current round number
     */
    public void handleControlMessage(RobotController rc, int msgValue, int roundNum) throws GameActionException {
        if (msgValue == 1111) {
            handleSaveChipsMessage(rc);
        } else if (msgValue == 2222) {
            handleStopSavingMessage();
        } else if (msgValue == 3333) {
            handleTowerBuiltMessage(rc, roundNum);
        }
    }

    /**
     * Update a global count from a message if the new value is higher.
     * @param msgValue Message value
     * @param baseValue Base value to subtract from message (e.g., 4000 for Splasher)
     * @param currentGlobalCount Current global count
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @param countType Type name for logging
     * @return New global count value, or current if not updated
     */
    private int updateGlobalCount(int msgValue, int baseValue, int currentGlobalCount, 
                                                    int senderID, int towerID, int roundNum, String countType) {
        int countFromMessage = msgValue - baseValue;
        if (countFromMessage > currentGlobalCount) {
            System.out.println("[" + countType + "_COUNT] Tower #" + towerID + " updated global " + countType + " count from message: " + countFromMessage + " (from #" + senderID + " at round " + roundNum + ")");
            return countFromMessage;
        }
        return currentGlobalCount;
    }

    /**
     * Update global count for a specific range.
     * @param rangeIndex Index in the ranges array
     * @param msgValue Message value
     * @param base Base value to subtract
     * @param senderID Sender ID
     * @param towerID Tower ID
     * @param roundNum Round number
     * @param countType Type name for logging
     */
    private void updateCountForRange(int rangeIndex, int msgValue, int base, 
                                                 int senderID, int towerID, int roundNum, String countType) {
        switch (rangeIndex) {
            case 0: // Splasher
                RobotPlayer.globalSplasherCount = updateGlobalCount(msgValue, base, RobotPlayer.globalSplasherCount, senderID, towerID, roundNum, countType);
                break;
            case 1: // Mopper
                RobotPlayer.globalMopperCount = updateGlobalCount(msgValue, base, RobotPlayer.globalMopperCount, senderID, towerID, roundNum, countType);
                break;
            case 2: // Money Tower
                RobotPlayer.globalMoneyTowerCount = updateGlobalCount(msgValue, base, RobotPlayer.globalMoneyTowerCount, senderID, towerID, roundNum, countType);
                break;
            case 3: // Paint Tower
                RobotPlayer.globalPaintTowerCount = updateGlobalCount(msgValue, base, RobotPlayer.globalPaintTowerCount, senderID, towerID, roundNum, countType);
                break;
            case 4: // Defense Tower
                RobotPlayer.globalDefenseTowerCount = updateGlobalCount(msgValue, base, RobotPlayer.globalDefenseTowerCount, senderID, towerID, roundNum, countType);
                break;
        }
    }

    /**
     * Handle count update messages (4000-8999) using lookup table.
     * @param msgValue Message value
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void handleCountUpdateMessage(int msgValue, int senderID, int towerID, int roundNum) {
        for (int i = 0; i < COUNT_UPDATE_RANGES.length; i++) {
            int min = COUNT_UPDATE_RANGES[i][0];
            int max = COUNT_UPDATE_RANGES[i][1];
            int base = COUNT_UPDATE_RANGES[i][2];
            
            if (msgValue >= min && msgValue < max) {
                updateCountForRange(i, msgValue, base, senderID, towerID, roundNum, COUNT_TYPE_NAMES[i]);
                return;
            }
        }
    }

    /**
     * Process tower messages and update global state.
     * Handles SAVE_CHIPS (1111), STOP_SAVING (2222), TOWER_BUILT (3333), count updates (4000-8999), and spawn counter (0-999).
     * @param rc RobotController instance
     * @param messages Array of messages to process
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @return Maximum counter value from messages (0-999), or -1 if none found
     */
    public int processMessages(RobotController rc, Message[] messages, int towerID, int roundNum) throws GameActionException {
        int maxCounterFromMessages = -1;
        for (Message m : messages) {
            int msgValue = m.getBytes();
            int senderID = m.getSenderID();
            
            // Handle control messages (1111, 2222, 3333)
            handleControlMessage(rc, msgValue, roundNum);
            
            // Handle count update messages (4000-8999)
            if (msgValue >= 4000 && msgValue < 9000) {
                handleCountUpdateMessage(msgValue, senderID, towerID, roundNum);
            }
            
            // Messages with values 0-999 are global spawn counter updates
            if (msgValue >= 0 && msgValue < 1000) {
                if (msgValue > maxCounterFromMessages) {
                    maxCounterFromMessages = msgValue;
                }
            }
        }
        return maxCounterFromMessages;
    }

    /**
     * Broadcast Splasher count periodically for coordination.
     * Uses message values 4000-4999 to encode Splasher count (4000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastSplasherCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local Splasher count periodically for coordination
        // Use message values 4000-4999 to encode Splasher count (4000 + count)
        int localSplasherCount = quotaManager.countNearbySplashers(rc);
        int localTowerCount = quotaManager.countNearbyTowers(rc);
        // Aggregate: local Splashers + estimate from global count
        int aggregatedCount = Math.max(localSplasherCount, RobotPlayer.globalSplasherCount >= 0 ? RobotPlayer.globalSplasherCount : 0);
        int splasherCountMessageValue = 4000 + aggregatedCount;
        
        // Only broadcast if we have a meaningful count to share
        if (aggregatedCount > 0 || localTowerCount > 0) {
            try {
                // Broadcast to nearby towers who can relay it
                RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo tower : nearbyTowers) {
                    if (rc.canSendMessage(tower.location, splasherCountMessageValue)) {
                        rc.sendMessage(tower.location, splasherCountMessageValue);
                    }
                }
                // Also broadcast globally if we have significant updates
                if (aggregatedCount > (RobotPlayer.globalSplasherCount >= 0 ? RobotPlayer.globalSplasherCount : 0)) {
                    rc.broadcastMessage(splasherCountMessageValue);
                    System.out.println("[SPLASHER_COUNT] Tower #" + towerID + " broadcasted Splasher count: " + aggregatedCount + " (local: " + localSplasherCount + ") at round " + roundNum);
                }
            } catch (Exception e) {
                System.out.println("[SPLASHER_COUNT] Tower #" + towerID + " failed to broadcast Splasher count: " + e.getMessage());
            }
        }
    }

    /**
     * Broadcast Mopper count periodically for coordination.
     * Uses message values 5000-5999 to encode Mopper count (5000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastMopperCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        // Broadcast local Mopper count periodically for coordination
        // Use message values 5000-5999 to encode Mopper count (5000 + count)
        int localMopperCount = quotaManager.countNearbyMoppers(rc);
        int localTowerCount = quotaManager.countNearbyTowers(rc);
        // Aggregate: local Moppers + estimate from global count
        int aggregatedMopperCount = Math.max(localMopperCount, RobotPlayer.globalMopperCount >= 0 ? RobotPlayer.globalMopperCount : 0);
        int mopperCountMessageValue = 5000 + aggregatedMopperCount;
        
        // Only broadcast if we have a meaningful count to share
        if (aggregatedMopperCount > 0 || localTowerCount > 0) {
            try {
                // Broadcast to nearby towers who can relay it
                RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo tower : nearbyTowers) {
                    if (rc.canSendMessage(tower.location, mopperCountMessageValue)) {
                        rc.sendMessage(tower.location, mopperCountMessageValue);
                    }
                }
                // Also broadcast globally if we have significant updates
                if (aggregatedMopperCount > (RobotPlayer.globalMopperCount >= 0 ? RobotPlayer.globalMopperCount : 0)) {
                    rc.broadcastMessage(mopperCountMessageValue);
                    System.out.println("[MOPPER_COUNT] Tower #" + towerID + " broadcasted Mopper count: " + aggregatedMopperCount + " (local: " + localMopperCount + ") at round " + roundNum);
                }
            } catch (Exception e) {
                System.out.println("[MOPPER_COUNT] Tower #" + towerID + " failed to broadcast Mopper count: " + e.getMessage());
            }
        }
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
        int effectiveGlobalCount = (globalCount >= 0) ? globalCount : 0;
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
                                                  int minValue, int maxValue, String towerTypeName, int initialCount) {
        try {
            sendToNearbyTowers(rc, messageValue);
            
            if (messageValue >= minValue && messageValue < maxValue) {
                if (shouldBroadcast(roundNum, aggregatedCount, globalCount, initialCount)) {
                    rc.broadcastMessage(messageValue);
                    System.out.println("[TOWER_COUNT] Tower #" + towerID + " broadcasted " + towerTypeName + " Tower count: " + aggregatedCount + " (local: " + localCount + ") at round " + roundNum);
                }
            }
        } catch (Exception e) {
            System.out.println("[TOWER_COUNT] Tower #" + towerID + " failed to broadcast " + towerTypeName + " Tower count: " + e.getMessage());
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
        int localMoneyTowerCount = quotaManager.countNearbyMoneyTowers(rc);
        int localPaintTowerCount = quotaManager.countNearbyPaintTowers(rc);
        int localDefenseTowerCount = quotaManager.countNearbyDefenseTowers(rc);
        
        // Aggregate: local counts + estimates from global counts
        int aggregatedMoneyCount = Math.max(localMoneyTowerCount, RobotPlayer.globalMoneyTowerCount >= 0 ? RobotPlayer.globalMoneyTowerCount : 0);
        int aggregatedPaintCount = Math.max(localPaintTowerCount, RobotPlayer.globalPaintTowerCount >= 0 ? RobotPlayer.globalPaintTowerCount : 0);
        int aggregatedDefenseCount = Math.max(localDefenseTowerCount, RobotPlayer.globalDefenseTowerCount >= 0 ? RobotPlayer.globalDefenseTowerCount : 0);
        
        int moneyTowerMessageValue = 6000 + aggregatedMoneyCount;
        int paintTowerMessageValue = 7000 + aggregatedPaintCount;
        int defenseTowerMessageValue = 8000 + aggregatedDefenseCount;
        
        // Broadcast Money Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, moneyTowerMessageValue, aggregatedMoneyCount, 
                                 localMoneyTowerCount, RobotPlayer.globalMoneyTowerCount, 6000, 7000, "Money", 1);
        
        // Broadcast Paint Tower count (initial count = 1)
        broadcastSingleTowerCount(rc, towerID, roundNum, paintTowerMessageValue, aggregatedPaintCount, 
                                 localPaintTowerCount, RobotPlayer.globalPaintTowerCount, 7000, 8000, "Paint", 1);
        
        // Broadcast Defense Tower count (initial count = 0)
        broadcastSingleTowerCount(rc, towerID, roundNum, defenseTowerMessageValue, aggregatedDefenseCount, 
                                 localDefenseTowerCount, RobotPlayer.globalDefenseTowerCount, 8000, 9000, "Defense", 0);
    }
}

