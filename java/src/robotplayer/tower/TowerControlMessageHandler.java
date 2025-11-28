package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

import static robotplayer.tower.MessageConstants.*;

/**
 * Handles control messages for towers (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
 */
public class TowerControlMessageHandler {
    
    /**
     * Safely broadcast a message, catching GameActionException specifically.
     * For high-priority messages, attempts broadcast immediately.
     * @param rc RobotController instance
     * @param messageValue Message value to broadcast
     * @param context Context description for logging
     * @param errorPrefix Prefix for error logging
     * @param isHighPriority true if this is a critical control message that must be sent
     * @return true if broadcast succeeded, false if it failed
     */
    private boolean safeBroadcast(RobotController rc, int messageValue, String context, String errorPrefix, boolean isHighPriority) {
        try {
            rc.broadcastMessage(messageValue);
            return true;
        } catch (GameActionException e) {
            String errorMsg = e.getMessage();
            if (errorMsg != null && errorMsg.contains("too many messages")) {
                if (isHighPriority) {
                    System.out.println("[" + errorPrefix + "] CRITICAL: Failed to broadcast " + context + 
                                     " due to message limit - coordination may fail!");
                } else {
                    System.out.println("[" + errorPrefix + "] Failed to broadcast " + context + 
                                     " due to message limit (non-critical)");
                }
            } else {
                System.out.println("[" + errorPrefix + "] Failed to broadcast " + context + ": " + errorMsg);
            }
            return false;
        }
    }
    
    /**
     * Handle SAVE_CHIPS message (1111).
     * @param rc RobotController instance
     */
    public void handleSaveChipsMessage(RobotController rc) {
        if (!RobotPlayer.savingChips) {
            RobotPlayer.savingChips = true;
            safeBroadcast(rc, SAVE_CHIPS, "SAVE_CHIPS", "SAVE_CHIPS", true);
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
            safeBroadcast(rc, TOWER_BUILT, "TOWER_BUILT", "TOWER_BUILT", true);
            RobotPlayer.lastTowerBuiltRound = roundNum;
        }
        
        if (currentChipsForTowerBuilt >= 1000) {
            // STOP_SAVING is critical - must succeed to exit saving mode
            safeBroadcast(rc, STOP_SAVING, "STOP_SAVING", "STOP_SAVING", true);
        }
    }

    /**
     * Handle control messages (SAVE_CHIPS, STOP_SAVING, TOWER_BUILT).
     * @param rc RobotController instance
     * @param msgValue Message value
     * @param roundNum Current round number
     */
    public void handleControlMessage(RobotController rc, int msgValue, int roundNum) {
        if (msgValue == SAVE_CHIPS) {
            handleSaveChipsMessage(rc);
        } else if (msgValue == STOP_SAVING) {
            handleStopSavingMessage();
        } else if (msgValue == TOWER_BUILT) {
            handleTowerBuiltMessage(rc, roundNum);
        }
    }
}

