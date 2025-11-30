package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

import static robotplayer.tower.MessageConstants.*;

/**
 * Facade for tower message processing and broadcasting.
 * Delegates to specialized handlers while maintaining backward-compatible public API.
 */
public class TowerMessageHandler {
    
    private final TowerControlMessageHandler controlHandler;
    private final TowerCountUpdater countUpdater;
    private final TowerCountBroadcaster countBroadcaster;
    
    public TowerMessageHandler(TowerQuotaManager quotaManager) {
        this.controlHandler = new TowerControlMessageHandler();
        this.countUpdater = new TowerCountUpdater();
        this.countBroadcaster = new TowerCountBroadcaster(quotaManager);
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
     * Get tower count message value for a newly built tower.
     * @param towerType The type of tower
     * @return Array with [messageValue, isNewTower] or null if not applicable
     */
    private int[] getNewTowerMessageValue(UnitType towerType) {
        switch (towerType) {
            case LEVEL_ONE_MONEY_TOWER:
                int currentMoneyCount = Math.max(RobotPlayer.globalMoneyTowerCount, 1);
                return new int[]{MONEY_TOWER_BASE + (currentMoneyCount + 1), 1};
            case LEVEL_ONE_PAINT_TOWER:
                int currentPaintCount = Math.max(RobotPlayer.globalPaintTowerCount, 1);
                return new int[]{PAINT_TOWER_BASE + (currentPaintCount + 1), 1};
            case LEVEL_ONE_DEFENSE_TOWER:
                int currentDefenseCount = Math.max(RobotPlayer.globalDefenseTowerCount, 0);
                return new int[]{DEFENSE_TOWER_BASE + (currentDefenseCount + 1), 1};
            default:
                return null;
        }
    }
    
    /**
     * Handle new tower broadcast for Level 1 towers.
     * Broadcasts tower type count immediately to propagate the update to all towers.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void handleNewTowerBroadcast(RobotController rc, int towerID, int roundNum) throws GameActionException {
        if (RobotPlayer.hasBroadcastedTowerType) {
            return;
        }
        
        UnitType towerType = rc.getType();
        int[] result = getNewTowerMessageValue(towerType);
        
        if (result != null && result[0] >= MONEY_TOWER_MIN && result[0] < DEFENSE_TOWER_MAX) {
            safeBroadcast(rc, result[0], "tower type count", towerID, "TOWER_SELF_BROADCAST");
            RobotPlayer.hasBroadcastedTowerType = true;
            System.out.println("[TOWER_SELF_BROADCAST] Tower #" + towerID + 
                             " (newly built " + towerType + ") broadcasted type count update " +
                             "(value: " + result[0] + ") at round " + roundNum);
        } else {
            RobotPlayer.hasBroadcastedTowerType = true;
        }
    }

    /**
     * Handle SAVE_CHIPS message (1111).
     * @param rc RobotController instance
     */
    public void handleSaveChipsMessage(RobotController rc) {
        controlHandler.handleSaveChipsMessage(rc);
    }

    /**
     * Handle STOP_SAVING message (2222).
     */
    public void handleStopSavingMessage() {
        controlHandler.handleStopSavingMessage();
    }

    /**
     * Handle TOWER_BUILT message (3333).
     * @param rc RobotController instance
     * @param roundNum Current round number
     */
    public void handleTowerBuiltMessage(RobotController rc, int roundNum) {
        controlHandler.handleTowerBuiltMessage(rc, roundNum);
    }

    /**
     * Handle control messages (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
     * @param rc RobotController instance
     * @param msgValue Message value
     * @param roundNum Current round number
     */
    public void handleControlMessage(RobotController rc, int msgValue, int roundNum) {
        controlHandler.handleControlMessage(rc, msgValue, roundNum);
    }

    /**
     * Handle count update messages (4000-8999).
     * @param msgValue Message value
     * @param senderID ID of the message sender
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void handleCountUpdateMessage(int msgValue, int senderID, int towerID, int roundNum) {
        countUpdater.handleCountUpdateMessage(msgValue, senderID, towerID, roundNum);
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
            if (msgValue >= COUNT_UPDATE_MIN && msgValue < COUNT_UPDATE_MAX) {
                handleCountUpdateMessage(msgValue, senderID, towerID, roundNum);
            }
            
            // Messages with values 0-999 are global spawn counter updates
            if (msgValue >= SPAWN_COUNTER_MIN && msgValue < SPAWN_COUNTER_MAX) {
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
        countBroadcaster.broadcastSplasherCount(rc, towerID, roundNum);
    }

    /**
     * Broadcast Mopper count periodically for coordination.
     * Uses message values 5000-5999 to encode Mopper count (5000 + count).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastMopperCount(RobotController rc, int towerID, int roundNum) throws GameActionException {
        countBroadcaster.broadcastMopperCount(rc, towerID, roundNum);
    }

    /**
     * Send message to nearby towers.
     * @param rc RobotController instance
     * @param messageValue Message value to send
     */
    public void sendToNearbyTowers(RobotController rc, int messageValue) throws GameActionException {
        countBroadcaster.sendToNearbyTowers(rc, messageValue);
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
        return countBroadcaster.shouldBroadcast(roundNum, aggregatedCount, globalCount, initialCount);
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
        countBroadcaster.broadcastSingleTowerCount(rc, towerID, roundNum, messageValue, 
                                                   aggregatedCount, localCount, globalCount, 
                                                   minValue, maxValue, towerTypeName, initialCount);
    }

    /**
     * Broadcast tower counts (Money, Paint, Defense) periodically for coordination.
     * Uses message values 6000-6999 for Money, 7000-7999 for Paint, 8000-8999 for Defense.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     */
    public void broadcastTowerCounts(RobotController rc, int towerID, int roundNum) throws GameActionException {
        countBroadcaster.broadcastTowerCounts(rc, towerID, roundNum);
    }
}
