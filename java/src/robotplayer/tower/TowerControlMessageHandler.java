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
     * @param rc RobotController instance
     * @param messageValue Message value to broadcast
     * @param context Context description for logging
     * @param errorPrefix Prefix for error logging
     */
    private void safeBroadcast(RobotController rc, int messageValue, String context, String errorPrefix) {
        try {
            rc.broadcastMessage(messageValue);
        } catch (GameActionException e) {
            System.out.println("[" + errorPrefix + "] Failed to broadcast " + context + ": " + e.getMessage());
        }
    }
    
    /**
     * Handle SAVE_CHIPS message (1111).
     * @param rc RobotController instance
     */
    public void handleSaveChipsMessage(RobotController rc) {
        if (!RobotPlayer.savingChips) {
            RobotPlayer.savingChips = true;
            safeBroadcast(rc, SAVE_CHIPS, "SAVE_CHIPS", "SAVE_CHIPS");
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
            safeBroadcast(rc, TOWER_BUILT, "TOWER_BUILT", "TOWER_BUILT");
            RobotPlayer.lastTowerBuiltRound = roundNum;
        }
        
        if (currentChipsForTowerBuilt >= 1000) {
            safeBroadcast(rc, STOP_SAVING, "STOP_SAVING", "STOP_SAVING");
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

