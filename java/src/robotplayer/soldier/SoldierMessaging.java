package robotplayer.soldier;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
import robotplayer.common.GameConstants;

/**
 * Handles all message broadcasting and communication for soldiers.
 * Manages signals to towers including SAVE_CHIPS, TOWER_BUILT, and tower count updates.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierMessaging {

    /**
     * Broadcasts a "Save Chips" signal (message value 1111) to the nearest tower
     * when the team's chips are below 1400 (buffer threshold protecting 1000 chips needed for Level 1 Tower).
     * This signal indicates to towers that they should pause robot production
     * and save chips for the 1000 chip cost (with 400 chip buffer for production costs).
     * 
     * @param rc The RobotController instance
     */
    public static void broadcastSaveChipsSignal(RobotController rc) throws GameActionException {
        // Check if chips are below buffer threshold (1400 chips = 1000 for construction + 400 buffer for production)
        int chips = rc.getChips();
        if (chips >= 1400) {
            return; // No need to save chips if we already have enough with buffer
        }
        
        int saveChipsMessageValue = 1111; // Reserved value for "Save Chips" signal
        int messagesSent = sendMessageToNearbyTowers(rc, saveChipsMessageValue, "SAVE_CHIPS");
        
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        int totalTowersFound = TowerUtils.countTowersInArray(nearbyRobots);
        
        if (messagesSent > 0) {
            System.out.println("[SAVE_CHIPS] Soldier at " + rc.getLocation() + " sent SAVE_CHIPS signal to " + messagesSent + "/" + totalTowersFound + " tower(s) (chips: " + chips + " < 1400)");
        } else {
            if (totalTowersFound == 0) {
                System.out.println("[SAVE_CHIPS] Soldier at " + rc.getLocation() + " found NO towers nearby to send SAVE_CHIPS (chips: " + chips + " < 1400)");
            } else {
                System.out.println("[SAVE_CHIPS] Soldier at " + rc.getLocation() + " found " + totalTowersFound + " tower(s) but could not send to any (chips: " + chips + " < 1400)");
            }
        }
    }

    /**
     * Sends a "Tower Built" signal (message value 3333) to all nearby towers
     * when a tower has been successfully completed.
     * This signal indicates to towers that construction was successful and they can
     * safely resume production (if chips >= 1000).
     * 
     * Note: Soldiers cannot use broadcastMessage() - only towers can.
     * This function uses sendMessage() to send TOWER_BUILT to each nearby tower,
     * which will then rebroadcast it using broadcastMessage() to propagate to all towers.
     * 
     * @param rc The RobotController instance
     */
    public static void broadcastTowerBuiltSignal(RobotController rc) throws GameActionException {
        int towerBuiltMessageValue = 3333; // Reserved value for "Tower Built" signal
        int messagesSent = sendMessageToNearbyTowers(rc, towerBuiltMessageValue, "TOWER_BUILT");
        
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        int totalTowersFound = TowerUtils.countTowersInArray(nearbyRobots);
        MapLocation soldierLoc = rc.getLocation();
        
        if (messagesSent > 0) {
            System.out.println("[TOWER_BUILT] Soldier at " + soldierLoc + " sent TOWER_BUILT signal to " + messagesSent + "/" + totalTowersFound + " tower(s)");
        } else {
            if (totalTowersFound == 0) {
                System.out.println("[TOWER_BUILT] Soldier at " + soldierLoc + " found NO towers nearby to send TOWER_BUILT");
            } else {
                System.out.println("[TOWER_BUILT] Soldier at " + soldierLoc + " found " + totalTowersFound + " tower(s) but could not send to any");
            }
        }
    }

    /**
     * Sends a tower count update message to all nearby towers when a tower is built.
     * Message values: 6000-6999 for Money Towers, 7000-7999 for Paint Towers, 8000-8999 for Defense Towers.
     * Towers will receive these messages and update their global count estimates, then rebroadcast to all towers.
     * 
     * Note: Soldiers cannot use broadcastMessage() - only towers can.
     * This function uses sendMessage() to send count updates to each nearby tower,
     * which will then rebroadcast it using broadcastMessage() to propagate to all towers.
     * 
     * @param rc The RobotController instance
     * @param messageValue The message value encoding the tower count (6000-8999 range)
     */
    public static void broadcastTowerCountUpdate(RobotController rc, int messageValue) throws GameActionException {
        String towerType = getTowerTypeFromMessageValue(messageValue);
        
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots == null) {
            return;
        }
        
        int messagesSent = 0;
        int soldierID = rc.getID();
        MapLocation soldierLoc = rc.getLocation();
        
        for (RobotInfo robot : nearbyRobots) {
            if (TowerUtils.isTowerType(robot.type)) {
                boolean sent = sendTowerCountMessageToTower(rc, robot.location, robot.getID(), messageValue, towerType, soldierID, soldierLoc);
                if (sent) {
                    messagesSent++;
                }
            }
        }
        
        int totalTowersFound = TowerUtils.countTowersInArray(nearbyRobots);
        logTowerCountUpdateResult(soldierLoc, towerType, messagesSent, totalTowersFound);
    }

    /**
     * Helper function: getTowerTypeFromMessageValue
     * Determines the tower type string from a message value.
     * 
     * @param messageValue The message value (6000-8999 range)
     * @return Tower type string (MONEY, PAINT, DEFENSE, or UNKNOWN)
     */
    private static String getTowerTypeFromMessageValue(int messageValue) {
        if (messageValue >= GameConstants.MONEY_TOWER_MESSAGE_BASE && messageValue < GameConstants.PAINT_TOWER_MESSAGE_BASE) {
            return GameConstants.TOWER_CATEGORY_MONEY;
        }
        if (messageValue >= GameConstants.PAINT_TOWER_MESSAGE_BASE && messageValue < GameConstants.DEFENSE_TOWER_MESSAGE_BASE) {
            return GameConstants.TOWER_CATEGORY_PAINT;
        }
        if (messageValue >= GameConstants.DEFENSE_TOWER_MESSAGE_BASE && messageValue < GameConstants.DEFENSE_TOWER_MESSAGE_BASE + GameConstants.MESSAGE_VALUE_RANGE) {
            return GameConstants.TOWER_CATEGORY_DEFENSE;
        }
        return GameConstants.TOWER_CATEGORY_UNKNOWN;
    }

    /**
     * Helper function: logTowerCountUpdateResult
     * Logs the result of a tower count update broadcast.
     * 
     * @param soldierLoc The location of the soldier
     * @param towerType The tower type string
     * @param messagesSent Number of messages successfully sent
     * @param totalTowersFound Total number of towers found
     */
    private static void logTowerCountUpdateResult(MapLocation soldierLoc, String towerType, int messagesSent, int totalTowersFound) {
        if (messagesSent > 0) {
            System.out.println("[TOWER_COUNT_UPDATE] Soldier at " + soldierLoc + " sent " + towerType + " Tower count update to " + messagesSent + "/" + totalTowersFound + " tower(s)");
        } else {
            if (totalTowersFound == 0) {
                System.out.println("[TOWER_COUNT_UPDATE] Soldier at " + soldierLoc + " found NO towers nearby to send " + towerType + " Tower count update");
            } else {
                System.out.println("[TOWER_COUNT_UPDATE] Soldier at " + soldierLoc + " found " + totalTowersFound + " tower(s) but could not send " + towerType + " Tower count update to any");
            }
        }
    }

    /**
     * Helper function: sendTowerCountMessageToTower
     * Sends a tower count update message to a single tower with detailed logging.
     * 
     * @param rc The RobotController instance
     * @param towerLoc The location of the tower
     * @param towerID The ID of the tower
     * @param messageValue The message value to send
     * @param towerType The tower type string for logging
     * @param soldierID The ID of the soldier
     * @param soldierLoc The location of the soldier
     * @return true if message was sent successfully, false otherwise
     */
    private static boolean sendTowerCountMessageToTower(RobotController rc, MapLocation towerLoc, int towerID, int messageValue, String towerType, int soldierID, MapLocation soldierLoc) throws GameActionException {
        if (rc.canSendMessage(towerLoc, messageValue)) {
            int bytecodeBefore = Clock.getBytecodeNum();
            rc.sendMessage(towerLoc, messageValue);
            int bytecodeAfter = Clock.getBytecodeNum();
            int bytecodeUsed = bytecodeAfter - bytecodeBefore;
            int bytecodeLimit = battlecode.common.GameConstants.ROBOT_BYTECODE_LIMIT;
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " sent " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
            return true;
        } else {
            int bytecodeAtCheck = Clock.getBytecodeNum();
            int bytecodeLimit = battlecode.common.GameConstants.ROBOT_BYTECODE_LIMIT;
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " cannot send " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
            return false;
        }
    }

    /**
     * Helper function: sendMessageToNearbyTowers
     * Sends a message to all nearby towers and returns the number of messages sent.
     * Handles tower filtering, message sending, logging, and counting.
     * 
     * @param rc The RobotController instance
     * @param messageValue The message value to send
     * @param messageType The message type string for logging (e.g., "SAVE_CHIPS", "TOWER_BUILT")
     * @return Number of messages successfully sent
     */
    private static int sendMessageToNearbyTowers(RobotController rc, int messageValue, String messageType) throws GameActionException {
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots == null) {
            return 0;
        }
        
        int messagesSent = 0;
        int soldierID = rc.getID();
        MapLocation soldierLoc = rc.getLocation();
        
        for (RobotInfo robot : nearbyRobots) {
            if (TowerUtils.isTowerType(robot.type)) {
                MapLocation towerLoc = robot.location;
                int towerID = robot.getID();
                if (rc.canSendMessage(towerLoc, messageValue)) {
                    int bytecodeBefore = Clock.getBytecodeNum();
                    rc.sendMessage(towerLoc, messageValue);
                    int bytecodeAfter = Clock.getBytecodeNum();
                    int bytecodeUsed = bytecodeAfter - bytecodeBefore;
                    int bytecodeLimit = battlecode.common.GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[" + messageType + "] Soldier #" + soldierID + " at " + soldierLoc + " sent " + messageType + " (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
                    messagesSent++;
                } else {
                    int bytecodeAtCheck = Clock.getBytecodeNum();
                    int bytecodeLimit = battlecode.common.GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[" + messageType + "] Soldier #" + soldierID + " at " + soldierLoc + " cannot send " + messageType + " (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
                }
            }
        }
        
        return messagesSent;
    }

    /**
     * Helper function: broadcastTowerCountUpdateSafely
     * Safely broadcasts a tower count update message with error handling.
     * 
     * @param rc The RobotController instance
     * @param messageValue The message value to broadcast
     * @param soldierID The ID of the soldier for logging
     * @param priorityTower The type of tower that was built
     */
    static void broadcastTowerCountUpdateSafely(RobotController rc, int messageValue, int soldierID, UnitType priorityTower) throws GameActionException {
        try {
            broadcastTowerCountUpdate(rc, messageValue);
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " broadcasted tower count update (value: " + messageValue + ") after building " + priorityTower);
        } catch (Exception e) {
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " failed to broadcast tower count update: " + e.getMessage());
        }
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierMessaging() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

