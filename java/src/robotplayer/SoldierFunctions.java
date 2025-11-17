package robotplayer;

// Battlecode stuff
import battlecode.common.*;

import java.util.Set;

public class SoldierFunctions {


    /** Here goes 2 new function for the soldier: 
     * One is called moveToObjective,
     * and another is called attackNearestEnemy.
     * The 
     */

    /**
     * Helper function: attemptEvasionMove
     * Attempts to move in an evasion direction (left or right rotation) when direct movement is blocked.
     * 
     * @param rc The RobotController instance
     * @param goalDirection The desired direction toward the target
     * @return true if an evasion move was executed, false otherwise
     */
    private static boolean attemptEvasionMove(RobotController rc, Direction goalDirection) throws GameActionException {
        // Try left rotation first (45 degrees left)
        Direction evasionDir = goalDirection.rotateLeft();
        if (rc.canMove(evasionDir)) {
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            return true;
        }
        
        // If left rotation is blocked, try right rotation (45 degrees right)
        evasionDir = goalDirection.rotateRight();
        if (rc.canMove(evasionDir)) {
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            return true;
        }
        
        return false; // No evasion move possible
    }

    /**
     * Helper function: findBestAlternativeDirection
     * Finds the best alternative direction when direct movement and evasion are blocked.
     * 
     * @param rc The RobotController instance
     * @param currentLoc Current location of the robot
     * @param target Target location
     * @param directions Array of all possible directions
     * @return Best direction to move, or null if no valid direction found
     */
    private static Direction findBestAlternativeDirection(RobotController rc, MapLocation currentLoc, MapLocation target, Direction[] directions) {
        int bestDist = currentLoc.distanceSquaredTo(target);
        Direction bestDir = null;
        
        for (Direction altDir : directions) {
            if (!rc.canMove(altDir)) {
                continue;
            }
            
            MapLocation nextLoc = currentLoc.add(altDir);
            int dist = nextLoc.distanceSquaredTo(target);
            if (dist < bestDist) {
                bestDist = dist;
                bestDir = altDir;
            }
        }
        
        return bestDir;
    }

    /** New Soldier Function 1: moveToObjective
     * The purpose for this function is let the soldier robot to make smart move toward to target
     * instead of doing a random movement.
     * 
     * Implements Bug Zero style obstacle evasion:
     * - Attempts to move directly toward target (D_Goal)
     * - If blocked, rotates 45 degrees to find adjacent evasion direction (D_Evasion)
     * - Executes one-step evasion, then re-attempts goal direction next turn
     */
    public static void moveToObjective(RobotController rc, MapLocation target, Direction[] directions ) throws GameActionException{
        // Check if movement is ready (cooldown check)
        if (!rc.isMovementReady()) {
            return;
        }
        
        MapLocation currentLoc = rc.getLocation();
        System.out.println("moveToObjective called. Current: " + currentLoc + ", Target: " + target);
        
        // Precondition: Already at the target location
        if (currentLoc.equals(target)) {
            System.out.println("Already at target location: " + target);
            return;
        }
        
        // Step 1 & 2: Attempt to move directly toward the target (D_Goal)
        Direction goalDirection = currentLoc.directionTo(target); 
        if (rc.canMove(goalDirection)) {
            System.out.println("Moving directly toward target in direction: " + goalDirection);
            rc.move(goalDirection);
            return;
        }
        
        // Step 3: Attempt evasion move (left or right rotation)
        if (attemptEvasionMove(rc, goalDirection)) {
            return; // Evasion move executed successfully
        }
        
        // Step 4: Fall back to best alternative direction
        Direction bestDir = findBestAlternativeDirection(rc, currentLoc, target, directions);
        if (bestDir != null) {
            System.out.println("Both adjacent directions blocked. Moving in best alternative direction: " + bestDir);
            rc.move(bestDir);
        } else {
            System.out.println("No valid move found this turn.");
        }
    }

    /**
     * Helper function: isUnoccupiedRuin
     * Checks if a ruin location is unoccupied and updates memory if occupied.
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location to check
     * @param knownTowerLocations The set of known tower locations (updated if occupied)
     * @return true if unoccupied, false otherwise
     */
    private static boolean isUnoccupiedRuin(RobotController rc, MapLocation ruinLoc, Set<MapLocation> knownTowerLocations) throws GameActionException {
        // First check memory - if we know this location has a tower, skip immediately
        if (knownTowerLocations.contains(ruinLoc)) {
            return false;
        }
        
        // Check if ruin is occupied by an allied tower
        if (!isOccupiedByAlliedTower(rc, ruinLoc)) {
            return true; // Ruin is not occupied
        } else {
            // Add to memory so we don't check it again
            knownTowerLocations.add(ruinLoc);
            return false;
        }
    }

    /**
     * Helper function: findClosestRuinInLocations
     * Finds the closest unoccupied ruin from an array of locations.
     * 
     * @param rc The RobotController instance
     * @param ruinLocations Array of ruin locations
     * @param knownTowerLocations The set of known tower locations
     * @return MapLocation of closest unoccupied ruin, or null if none found
     */
    private static MapLocation findClosestRuinInLocations(RobotController rc, MapLocation[] ruinLocations, Set<MapLocation> knownTowerLocations) throws GameActionException {
        if (ruinLocations == null) {
            return null;
        }
        
        MapLocation myLoc = rc.getLocation();
        MapLocation closestRuin = null;
        int minDistanceSquared = Integer.MAX_VALUE;
        
        for (MapLocation ruinLoc : ruinLocations) {
            if (isUnoccupiedRuin(rc, ruinLoc, knownTowerLocations)) {
                int distanceSquared = myLoc.distanceSquaredTo(ruinLoc);
                if (distanceSquared < minDistanceSquared) {
                    minDistanceSquared = distanceSquared;
                    closestRuin = ruinLoc;
                }
            }
        }
        
        return closestRuin;
    }

    /**
     * Helper function: findClosestRuinInMapInfos
     * Finds the closest unoccupied ruin from an array of MapInfo tiles.
     * 
     * @param rc The RobotController instance
     * @param mapInfos Array of MapInfo tiles
     * @param knownTowerLocations The set of known tower locations
     * @return MapLocation of closest unoccupied ruin, or null if none found
     */
    private static MapLocation findClosestRuinInMapInfos(RobotController rc, MapInfo[] mapInfos, Set<MapLocation> knownTowerLocations) throws GameActionException {
        if (mapInfos == null) {
            return null;
        }
        
        MapLocation myLoc = rc.getLocation();
        MapLocation closestRuin = null;
        int minDistanceSquared = Integer.MAX_VALUE;
        
        for (MapInfo tile : mapInfos) {
            if (tile.hasRuin()) {
                MapLocation ruinLoc = tile.getMapLocation();
                if (isUnoccupiedRuin(rc, ruinLoc, knownTowerLocations)) {
                    int distanceSquared = myLoc.distanceSquaredTo(ruinLoc);
                    if (distanceSquared < minDistanceSquared) {
                        minDistanceSquared = distanceSquared;
                        closestRuin = ruinLoc;
                    }
                }
            }
        }
        
        return closestRuin;
    }

    /** New Soldier Function 2: findClosestRuin
     * Finds the closest visible, unoccupied ruin to the robot's current location.
     * Uses rc.senseNearbyRuins() if available, otherwise falls back to senseNearbyMapInfos().
     * Filters out ruins that already have allied towers built on them using memory and isOccupiedByAlliedTower().
     * Returns the MapLocation of the closest unoccupied ruin based on minimum distance squared.
     * 
     * @param rc The RobotController instance
     * @param knownTowerLocations The set of known allied tower locations to check against memory
     * @return MapLocation of the closest visible unoccupied ruin, or null if no unoccupied ruins are visible
     */
    public static MapLocation findClosestRuin(RobotController rc, Set<MapLocation> knownTowerLocations) throws GameActionException {
        // Try using senseNearbyRuins() first (per requirement)
        try {
            MapLocation[] nearbyRuins = rc.senseNearbyRuins(-1);
            MapLocation closestRuin = findClosestRuinInLocations(rc, nearbyRuins, knownTowerLocations);
            if (closestRuin != null) {
                return closestRuin;
            }
        } catch (Exception e) {
            // senseNearbyRuins() may not exist or may have returned empty array
            // Fall through to fallback method using senseNearbyMapInfos()
        }
        
        // Fallback: Use senseNearbyMapInfos() and filter for unoccupied ruins
        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        return findClosestRuinInMapInfos(rc, nearbyTiles, knownTowerLocations);
    }

    /**
     * Helper function: findNearestEnemy
     * Finds the nearest enemy robot from an array of enemies.
     * 
     * @param rc The RobotController instance
     * @param enemies Array of enemy robots
     * @return RobotInfo of the nearest enemy, or null if no enemies
     */
    private static RobotInfo findNearestEnemy(RobotController rc, RobotInfo[] enemies) {
        if (enemies == null || enemies.length == 0) {
            return null;
        }
        
        RobotInfo nearestEnemy = null;
        int minDist = Integer.MAX_VALUE;
        MapLocation myLoc = rc.getLocation();
        
        for (RobotInfo enemy : enemies) {
            int dist = myLoc.distanceSquaredTo(enemy.getLocation());
            if (dist < minDist) {
                minDist = dist;
                nearestEnemy = enemy;
            }
        }
        
        return nearestEnemy;
    }

    /**
     * Helper function: moveTowardEnemyOrExplore
     * Moves toward an enemy if provided, otherwise explores randomly.
     * 
     * @param rc The RobotController instance
     * @param directions Array of all possible directions for movement
     * @param nearestEnemy The nearest enemy to move toward, or null to explore
     */
    private static void moveTowardEnemyOrExplore(RobotController rc, Direction[] directions, RobotInfo nearestEnemy) throws GameActionException {
        if (!rc.isMovementReady()) {
            return;
        }
        
        if (nearestEnemy != null) {
            // Move toward the enemy
            Direction dirToEnemy = rc.getLocation().directionTo(nearestEnemy.getLocation());
            if (rc.canMove(dirToEnemy)) {
                rc.move(dirToEnemy);
                return;
            }
        }
        
        // Explore randomly if no enemy or can't move toward enemy
        Direction randomDir = directions[(int)(Math.random() * directions.length)];
        if (rc.canMove(randomDir)) {
            rc.move(randomDir);
        } else {
            // Try other directions if the random one is blocked
            for (Direction dir : directions) {
                if (rc.canMove(dir)) {
                    rc.move(dir);
                    break;
                }
            }
        }
    }

    /** New Soldier Function 3: attackNearestEnemy
     * The purpose of this function is to let the soldier robot 
     * to actively seek out and attack the nearest enemy robot if no ruins are present.
     * If no enemies are found, the soldier will explore by moving randomly to search for new areas.
     * 
     * @param rc The RobotController instance
     * @param directions Array of all possible directions for movement
     */
    public static void attackNearestEnemy(RobotController rc, Direction[] directions) throws GameActionException{
        // Sense all nearby enemy robots
        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        System.out.println("attackNearestEnemy called. Enemies found: " + (enemies != null ? enemies.length : 0));
        
        // Find the nearest enemy
        RobotInfo nearestEnemy = findNearestEnemy(rc, enemies);
        
        if (nearestEnemy == null) {
            // No enemies nearby - explore by moving randomly
            System.out.println("No enemies nearby. Exploring by moving randomly.");
            moveTowardEnemyOrExplore(rc, directions, null);
            return;
        }
        
        // Attack the closest enemy if possible
        if (rc.canAttack(nearestEnemy.getLocation())) {
            System.out.println("Attacking nearest enemy at: " + nearestEnemy.getLocation());
            rc.attack(nearestEnemy.getLocation());
        } else {
            System.out.println("Nearest enemy not in attack range.");
            // Move toward the enemy if we can't attack yet
            moveTowardEnemyOrExplore(rc, directions, nearestEnemy);
        }
    }

    /** New Soldier Function 4: updateKnownAlliedTowers
     * Scans nearby allied robots and updates the soldier's memory of known allied tower locations.
     * This should be called each turn to keep the memory current.
     * 
     * @param rc The RobotController instance
     * @param knownTowerLocations The set to update with known allied tower locations
     */
    public static void updateKnownAlliedTowers(RobotController rc, Set<MapLocation> knownTowerLocations) throws GameActionException {
        // Scan all nearby allied robots
        RobotInfo[] nearbyAllies = rc.senseNearbyRobots(-1, rc.getTeam());
        
        // Filter for towers and add their locations to memory
        for (RobotInfo ally : nearbyAllies) {
            if (isTowerType(ally.type)) {
                knownTowerLocations.add(ally.location);
            }
        }
    }

    /** New Soldier Function 5: isOccupiedByAlliedTower
     * Checks if a given location is occupied by an allied tower.
     * Returns true if there is a robot at the location AND it is an allied tower
     * (any level of Paint, Money, or Defense tower).
     * Returns false if the location is empty or contains a non-tower unit.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The location to check for an allied tower
     * @return true if targetLoc contains an allied tower, false otherwise
     */
    public static boolean isOccupiedByAlliedTower(RobotController rc, MapLocation targetLoc) throws GameActionException {
        // Check if there's a robot at the target location
        RobotInfo robotAtLocation = rc.senseRobotAtLocation(targetLoc);
        
        // If no robot, location is not occupied by a tower
        if (robotAtLocation == null) {
            return false;
        }
        
        // Check if the robot is an ally (should always be true if we're checking, but be safe)
        if (robotAtLocation.getTeam() != rc.getTeam()) {
            return false;
        }
        
        // Check if the robot is a tower type
        return isTowerType(robotAtLocation.type);
    }

    /** New Soldier Function 6: findNearestTower
     * Finds the nearest allied tower to the soldier's current location.
     * Filters for all tower types (Paint, Money, Defense) at all levels (1-3).
     * Returns the RobotInfo of the closest tower based on distance squared, or null if none found.
     * 
     * @param rc The RobotController instance
     * @return RobotInfo of the closest tower, or null if no towers are nearby
     */
    public static RobotInfo findNearestTower(RobotController rc) throws GameActionException {
        MapLocation myLoc = rc.getLocation();
        RobotInfo nearestTower = null;
        int minDistanceSquared = Integer.MAX_VALUE;
        
        // Find all nearby allied robots
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        
        // Filter for towers and find the closest one
        for (RobotInfo robot : nearbyRobots) {
            if (isTowerType(robot.type)) {
                int distanceSquared = myLoc.distanceSquaredTo(robot.location);
                if (distanceSquared < minDistanceSquared) {
                    minDistanceSquared = distanceSquared;
                    nearestTower = robot;
                }
            }
        }
        
        return nearestTower;
    }

    /** New Soldier Function 5: broadcastSaveChipsSignal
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
        int totalTowersFound = countTowersInArray(nearbyRobots);
        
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

    /** New Soldier Function 6: broadcastTowerBuiltSignal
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
        int totalTowersFound = countTowersInArray(nearbyRobots);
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

    /** New Soldier Function 6.5: broadcastTowerCountUpdate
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
    /**
     * Message value constants for tower count updates.
     */
    private static final int MONEY_TOWER_MESSAGE_BASE = 6000;
    private static final int PAINT_TOWER_MESSAGE_BASE = 7000;
    private static final int DEFENSE_TOWER_MESSAGE_BASE = 8000;
    private static final int MESSAGE_VALUE_RANGE = 1000;

    /**
     * Helper function: getTowerTypeFromMessageValue
     * Determines the tower type string from a message value.
     * 
     * @param messageValue The message value (6000-8999 range)
     * @return Tower type string (MONEY, PAINT, DEFENSE, or UNKNOWN)
     */
    private static String getTowerTypeFromMessageValue(int messageValue) {
        if (messageValue >= MONEY_TOWER_MESSAGE_BASE && messageValue < PAINT_TOWER_MESSAGE_BASE) {
            return TOWER_CATEGORY_MONEY;
        }
        if (messageValue >= PAINT_TOWER_MESSAGE_BASE && messageValue < DEFENSE_TOWER_MESSAGE_BASE) {
            return TOWER_CATEGORY_PAINT;
        }
        if (messageValue >= DEFENSE_TOWER_MESSAGE_BASE && messageValue < DEFENSE_TOWER_MESSAGE_BASE + MESSAGE_VALUE_RANGE) {
            return TOWER_CATEGORY_DEFENSE;
        }
        return TOWER_CATEGORY_UNKNOWN;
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
            int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " sent " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
            return true;
        } else {
            int bytecodeAtCheck = Clock.getBytecodeNum();
            int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " cannot send " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
            return false;
        }
    }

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
            if (isTowerType(robot.type)) {
                boolean sent = sendTowerCountMessageToTower(rc, robot.location, robot.getID(), messageValue, towerType, soldierID, soldierLoc);
                if (sent) {
                    messagesSent++;
                }
            }
        }
        
        int totalTowersFound = countTowersInArray(nearbyRobots);
        logTowerCountUpdateResult(soldierLoc, towerType, messagesSent, totalTowersFound);
    }

    /** New Soldier Function 7: isPaintingComplete
     * Checks if all pattern tiles have paint matching their marks.
     * Returns true only if all marked tiles (non-EMPTY marks) have matching paint.
     * Returns false if any marked tile has mismatched paint or no pattern is marked.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     * @return true if all marked tiles have matching paint, false otherwise
     */
    public static boolean isPaintingComplete(RobotController rc, MapLocation targetLoc) throws GameActionException {
        // Get all tiles in the pattern radius (8 tiles from targetLoc)
        MapInfo[] patternTiles = rc.senseNearbyMapInfos(targetLoc, 8);
        
        // Track if we found any marked tiles
        boolean foundMarkedTile = false;
        
        // Check each tile in the pattern
        for (MapInfo tile : patternTiles) {
            PaintType mark = tile.getMark();
            
            // Skip tiles with no mark (EMPTY)
            if (mark == PaintType.EMPTY) {
                continue;
            }
            
            // Found a marked tile
            foundMarkedTile = true;
            
            // Check if the paint matches the mark
            PaintType paint = tile.getPaint();
            if (mark != paint) {
                // Mismatch found - painting is incomplete
                return false;
            }
        }
        
        // If we found marked tiles and all matched, painting is complete
        // If no marked tiles were found, painting is not complete (no pattern marked)
        return foundMarkedTile;
    }

    /** New Soldier Function 9: countTowerType
     * Counts nearby towers of a specific type within sensor range.
     * 
     * @param rc The RobotController instance
     * @param type The UnitType to count (e.g., LEVEL_ONE_PAINT_TOWER)
     * @return Count of nearby towers of the specified type
     */
    public static int countTowerType(RobotController rc, UnitType type) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyRobots == null) {
            return 0;
        }
        
        for (RobotInfo robot : nearbyRobots) {
            if (robot.type == type) {
                count++;
            }
        }
        
        return count;
    }

    /**
     * Enemy detection radius squared for tower building priority.
     * Value of 20 represents the standard maximum vision radius for a robot.
     * Defense Tower attack range is radius squared 16, so 20 ensures detection
     * just before enemies are fully in range to attack the eventual tower.
     */
    private static final int ENEMY_DETECTION_RADIUS_SQUARED = 20;

    /**
     * Early game limit for tower count.
     * When total towers are below this limit, prioritize rapid economic growth
     * by building Money/Paint towers based on current counts.
     */
    private static final int EARLY_GAME_LIMIT = 4;

    /**
     * Defense Tower percentage denominator.
     * Ensures at least 1/5 (20%) of towers are Defense Towers for perimeter defense.
     */
    private static final int DEFENSE_TOWER_PERCENTAGE_DENOMINATOR = 5;

    /**
     * Helper function: isTowerType
     * Checks if a UnitType is any level of Paint, Money, or Defense tower.
     * 
     * @param type The UnitType to check
     * @return true if type is any tower type, false otherwise
     */
    private static boolean isTowerType(UnitType type) {
        return type == UnitType.LEVEL_ONE_PAINT_TOWER ||
               type == UnitType.LEVEL_TWO_PAINT_TOWER ||
               type == UnitType.LEVEL_THREE_PAINT_TOWER ||
               type == UnitType.LEVEL_ONE_MONEY_TOWER ||
               type == UnitType.LEVEL_TWO_MONEY_TOWER ||
               type == UnitType.LEVEL_THREE_MONEY_TOWER ||
               type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
               type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
               type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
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
            if (isTowerType(robot.type)) {
                MapLocation towerLoc = robot.location;
                int towerID = robot.getID();
                if (rc.canSendMessage(towerLoc, messageValue)) {
                    int bytecodeBefore = Clock.getBytecodeNum();
                    rc.sendMessage(towerLoc, messageValue);
                    int bytecodeAfter = Clock.getBytecodeNum();
                    int bytecodeUsed = bytecodeAfter - bytecodeBefore;
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[" + messageType + "] Soldier #" + soldierID + " at " + soldierLoc + " sent " + messageType + " (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
                    messagesSent++;
                } else {
                    int bytecodeAtCheck = Clock.getBytecodeNum();
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[" + messageType + "] Soldier #" + soldierID + " at " + soldierLoc + " cannot send " + messageType + " (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
                }
            }
        }
        
        return messagesSent;
    }

    /**
     * Helper function: countTowersInArray
     * Counts the number of towers in a RobotInfo array.
     * 
     * @param robots Array of RobotInfo to count
     * @return Number of towers found
     */
    private static int countTowersInArray(RobotInfo[] robots) {
        if (robots == null) {
            return 0;
        }
        int count = 0;
        for (RobotInfo robot : robots) {
            if (isTowerType(robot.type)) {
                count++;
            }
        }
        return count;
    }

    /** Helper function: countEnemiesNearRuin
     * Counts enemy units within a specified radius squared of a ruin location.
     * Used to determine if Defense Tower priority should be triggered (>= 2 enemies).
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built
     * @param radiusSquared The detection radius squared (distance threshold)
     * @return Count of enemy units within radiusSquared distance of ruinLoc
     */
    private static int countEnemiesNearRuin(RobotController rc, MapLocation ruinLoc, int radiusSquared) throws GameActionException {
        // Sense all nearby enemy robots within the maximum sensor range
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyEnemies == null) {
            return 0;
        }
        
        int enemyCount = 0;
        for (RobotInfo enemy : nearbyEnemies) {
            // Check if enemy is within radiusSquared distance of the ruin location
            int distanceSquared = ruinLoc.distanceSquaredTo(enemy.location);
            if (distanceSquared <= radiusSquared) {
                enemyCount++;
            }
        }
        
        return enemyCount;
    }

    /**
     * Inner class to hold tower counts for priority calculation.
     */
    private static class TowerCounts {
        final int moneyTowers;
        final int paintTowers;
        final int defenseTowers;
        final int totalTowers;
        
        TowerCounts(int moneyTowers, int paintTowers, int defenseTowers) {
            this.moneyTowers = moneyTowers;
            this.paintTowers = paintTowers;
            this.defenseTowers = defenseTowers;
            this.totalTowers = moneyTowers + paintTowers + defenseTowers;
        }
    }

    /**
     * Helper function: checkEnemyThreat
     * Checks if there are enough enemies near the ruin to prioritize Defense Tower.
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built
     * @return LEVEL_ONE_DEFENSE_TOWER if >= 2 enemies, null otherwise
     */
    private static UnitType checkEnemyThreat(RobotController rc, MapLocation ruinLoc) throws GameActionException {
        int enemiesNearRuin = countEnemiesNearRuin(rc, ruinLoc, ENEMY_DETECTION_RADIUS_SQUARED);
        if (enemiesNearRuin >= 2) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        return null;
    }

    /**
     * Helper function: getTowerCounts
     * Gets tower counts from local and global sources, returning the maximum of each.
     * 
     * @param rc The RobotController instance
     * @return TowerCounts object with all tower counts
     */
    private static TowerCounts getTowerCounts(RobotController rc) throws GameActionException {
        // Count local towers
        int localMoneyTowers = countTowerType(rc, UnitType.LEVEL_ONE_MONEY_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_TWO_MONEY_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_THREE_MONEY_TOWER);
        int localPaintTowers = countTowerType(rc, UnitType.LEVEL_ONE_PAINT_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_TWO_PAINT_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_THREE_PAINT_TOWER);
        int localDefenseTowers = countTowerType(rc, UnitType.LEVEL_ONE_DEFENSE_TOWER) +
                                countTowerType(rc, UnitType.LEVEL_TWO_DEFENSE_TOWER) +
                                countTowerType(rc, UnitType.LEVEL_THREE_DEFENSE_TOWER);
        
        // Get global counts
        int globalMoneyTowers = RobotPlayer.getGlobalMoneyTowerCount();
        int globalPaintTowers = RobotPlayer.getGlobalPaintTowerCount();
        int globalDefenseTowers = RobotPlayer.getGlobalDefenseTowerCount();
        
        // Use maximum of global and local counts
        int moneyTowers = Math.max(localMoneyTowers, globalMoneyTowers >= 0 ? globalMoneyTowers : 0);
        int paintTowers = Math.max(localPaintTowers, globalPaintTowers >= 0 ? globalPaintTowers : 0);
        int defenseTowers = Math.max(localDefenseTowers, globalDefenseTowers >= 0 ? globalDefenseTowers : 0);
        
        return new TowerCounts(moneyTowers, paintTowers, defenseTowers);
    }

    /**
     * Helper function: checkEarlyGameLogic
     * Determines tower type for early game (totalTowers < 4).
     * 
     * @param totalTowers Total number of towers
     * @param enemiesNearRuin Number of enemies near the ruin
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build, or null if not in early game
     */
    private static UnitType checkEarlyGameLogic(int totalTowers, int enemiesNearRuin, int moneyTowers, int paintTowers) {
        if (totalTowers >= EARLY_GAME_LIMIT) {
            return null; // Not in early game
        }
        
        // Check for any enemies near the ruin - if present, prioritize defense even in early game
        if (enemiesNearRuin >= 1) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        
        // No immediate threat - proceed with economic growth logic
        if (moneyTowers < paintTowers) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        } else if (paintTowers < moneyTowers) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        } else {
            // Tie: Favor Paint Tower when counts are equal to prevent Money bias
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
    }

    /**
     * Helper function: checkDefensePercentage
     * Checks if Defense Tower percentage requirement is met.
     * 
     * @param totalTowers Total number of towers
     * @param defenseTowers Number of defense towers
     * @return LEVEL_ONE_DEFENSE_TOWER if below threshold, null otherwise
     */
    private static UnitType checkDefensePercentage(int totalTowers, int defenseTowers) {
        int requiredDefense = (totalTowers + 4) / DEFENSE_TOWER_PERCENTAGE_DENOMINATOR; // Ceiling function
        if (defenseTowers < requiredDefense) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        return null;
    }

    /**
     * Helper function: checkResourceBalance
     * Checks if resource balance requires building a specific tower type.
     * 
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build if imbalance detected, null otherwise
     */
    private static UnitType checkResourceBalance(int moneyTowers, int paintTowers) {
        // If paint towers are critically low (paintTowers * 3 < moneyTowers * 2)
        if (paintTowers * 3 < moneyTowers * 2) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
        
        // If money towers are critically low (moneyTowers * 3 < paintTowers * 2)
        if (moneyTowers * 3 < paintTowers * 2) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        }
        
        return null; // Resources are balanced
    }

    /**
     * Helper function: getDefaultTowerType
     * Returns the default tower type when all other priorities are satisfied.
     * 
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build
     */
    private static UnitType getDefaultTowerType(int moneyTowers, int paintTowers) {
        if (moneyTowers == paintTowers) {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Favor Paint when equal
        } else if (moneyTowers < paintTowers) {
            return UnitType.LEVEL_ONE_MONEY_TOWER; // Money is behind
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Paint is behind
        }
    }

    /** New Soldier Function 10: getTowerBuildingPriority
     * Determines the next tower type to build based on sophisticated strategic priority:
     * Priority 0 (Highest): Defense Tower when enemies are nearby (>= 2 enemies within radius squared 20)
     * Priority 1: Early game logic (totalTowers < 4) - check for enemies first, then prioritize Money/Paint for rapid economic growth with alternating tie-breaker (even → Money, odd → Paint)
     * Priority 2: Defense Tower percentage check - ensure at least 20% are Defense Towers using ceiling function (runs before ratio checks for proactive defense)
     * Priority 3: Resource balance with ratios (1.5x threshold) - address critical resource imbalances
     * Priority 4: Default alternation - alternate Money/Paint when resources are balanced (even → Money, odd → Paint)
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built (used for enemy proximity check)
     * @return UnitType representing the priority tower to build
     */
    public static UnitType getTowerBuildingPriority(RobotController rc, MapLocation ruinLoc) throws GameActionException {
        // Priority 0 (Highest): Check for enemy proximity - Defense Tower priority
        UnitType enemyThreatResult = checkEnemyThreat(rc, ruinLoc);
        if (enemyThreatResult != null) {
            return enemyThreatResult;
        }
        
        // Get tower counts
        TowerCounts counts = getTowerCounts(rc);
        int enemiesNearRuin = countEnemiesNearRuin(rc, ruinLoc, ENEMY_DETECTION_RADIUS_SQUARED);
        
        // Priority 1: Early game logic
        UnitType earlyGameResult = checkEarlyGameLogic(counts.totalTowers, enemiesNearRuin, counts.moneyTowers, counts.paintTowers);
        if (earlyGameResult != null) {
            return earlyGameResult;
        }
        
        // Priority 2: Defense Tower percentage check
        UnitType defensePercentageResult = checkDefensePercentage(counts.totalTowers, counts.defenseTowers);
        if (defensePercentageResult != null) {
            return defensePercentageResult;
        }
        
        // Priority 3: Resource balance with ratios
        UnitType resourceBalanceResult = checkResourceBalance(counts.moneyTowers, counts.paintTowers);
        if (resourceBalanceResult != null) {
            return resourceBalanceResult;
        }
        
        // Priority 4: Default alternation
        return getDefaultTowerType(counts.moneyTowers, counts.paintTowers);
    }

    /**
     * Helper function: attemptTowerCompletion
     * Attempts to complete a tower at the target location using strategic priority.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     * @param chips Current chip count (injected parameter)
     * @return UnitType of the tower that was built, or null if no tower was built
     */
    private static UnitType attemptTowerCompletion(RobotController rc, MapLocation targetLoc, int chips) throws GameActionException {
        if (chips < 1000) {
            return null; // Not enough chips
        }
        
        // Use strategic tower building priority: Defense (enemy threat) → Money/Paint (economy balance)
        UnitType priorityTower = getTowerBuildingPriority(rc, targetLoc);
        
        // Only build the priority tower type - no fallback logic
        if (rc.canCompleteTowerPattern(priorityTower, targetLoc)) {
            rc.completeTowerPattern(priorityTower, targetLoc);
            
            if (priorityTower == UnitType.LEVEL_ONE_PAINT_TOWER) {
                rc.setTimelineMarker("Tower built", 0, 255, 0);
                System.out.println("Built a paint tower at " + targetLoc + "!");
            } else if (priorityTower == UnitType.LEVEL_ONE_MONEY_TOWER) {
                rc.setTimelineMarker("Tower built", 0, 255, 255);
                System.out.println("Built a money tower at " + targetLoc + "!");
            } else if (priorityTower == UnitType.LEVEL_ONE_DEFENSE_TOWER) {
                rc.setTimelineMarker("Tower built", 255, 255, 0);
                System.out.println("Built a defense tower at " + targetLoc + "!");
            }
            
            return priorityTower;
        }
        
        return null; // Could not complete tower
    }

    /**
     * Enum-like constants for tower categories.
     */
    private static final String TOWER_CATEGORY_MONEY = "MONEY";
    private static final String TOWER_CATEGORY_PAINT = "PAINT";
    private static final String TOWER_CATEGORY_DEFENSE = "DEFENSE";
    private static final String TOWER_CATEGORY_UNKNOWN = "UNKNOWN";

    /**
     * Helper function: isMoneyTower
     * Checks if a UnitType is any level of Money tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Money tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isMoneyTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_MONEY_TOWER ||
               towerType == UnitType.LEVEL_TWO_MONEY_TOWER ||
               towerType == UnitType.LEVEL_THREE_MONEY_TOWER;
    }

    /**
     * Helper function: isPaintTower
     * Checks if a UnitType is any level of Paint tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Paint tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isPaintTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_PAINT_TOWER ||
               towerType == UnitType.LEVEL_TWO_PAINT_TOWER ||
               towerType == UnitType.LEVEL_THREE_PAINT_TOWER;
    }

    /**
     * Helper function: isDefenseTower
     * Checks if a UnitType is any level of Defense tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Defense tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isDefenseTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
               towerType == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
               towerType == UnitType.LEVEL_THREE_DEFENSE_TOWER;
    }

    /**
     * Helper function: getTowerCategory
     * Determines the category (MONEY, PAINT, DEFENSE) of a tower type.
     * 
     * @param towerType The UnitType to categorize
     * @return Category string (MONEY, PAINT, DEFENSE, or UNKNOWN)
     */
    private static String getTowerCategory(UnitType towerType) {
        if (isMoneyTower(towerType)) {
            return TOWER_CATEGORY_MONEY;
        }
        if (isPaintTower(towerType)) {
            return TOWER_CATEGORY_PAINT;
        }
        if (isDefenseTower(towerType)) {
            return TOWER_CATEGORY_DEFENSE;
        }
        return TOWER_CATEGORY_UNKNOWN;
    }

    /**
     * Helper function: updateMoneyTowerCount
     * Updates the global money tower count and returns the message value.
     * 
     * @return Message value (6000 + updated count) or -1 if update failed
     */
    private static int updateMoneyTowerCount() {
        int currentMoneyCount = RobotPlayer.getGlobalMoneyTowerCount();
        RobotPlayer.globalMoneyTowerCount = (currentMoneyCount >= 0 ? currentMoneyCount : 0) + 1;
        return 6000 + RobotPlayer.getGlobalMoneyTowerCount();
    }

    /**
     * Helper function: updatePaintTowerCount
     * Updates the global paint tower count and returns the message value.
     * 
     * @return Message value (7000 + updated count) or -1 if update failed
     */
    private static int updatePaintTowerCount() {
        int currentPaintCount = RobotPlayer.getGlobalPaintTowerCount();
        RobotPlayer.globalPaintTowerCount = (currentPaintCount >= 0 ? currentPaintCount : 0) + 1;
        return 7000 + RobotPlayer.getGlobalPaintTowerCount();
    }

    /**
     * Helper function: updateDefenseTowerCount
     * Updates the global defense tower count and returns the message value.
     * 
     * @return Message value (8000 + updated count) or -1 if update failed
     */
    private static int updateDefenseTowerCount() {
        int currentDefenseCount = RobotPlayer.getGlobalDefenseTowerCount();
        RobotPlayer.globalDefenseTowerCount = (currentDefenseCount >= 0 ? currentDefenseCount : 0) + 1;
        return 8000 + RobotPlayer.getGlobalDefenseTowerCount();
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
    private static void broadcastTowerCountUpdateSafely(RobotController rc, int messageValue, int soldierID, UnitType priorityTower) throws GameActionException {
        try {
            broadcastTowerCountUpdate(rc, messageValue);
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " broadcasted tower count update (value: " + messageValue + ") after building " + priorityTower);
        } catch (Exception e) {
            System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " failed to broadcast tower count update: " + e.getMessage());
        }
    }

    /**
     * Helper function: updateTowerCounts
     * Updates global tower counts and broadcasts count update message.
     * 
     * @param rc The RobotController instance
     * @param priorityTower The type of tower that was built
     * @param soldierID The ID of the soldier for logging
     */
    private static void updateTowerCounts(RobotController rc, UnitType priorityTower, int soldierID) throws GameActionException {
        String category = getTowerCategory(priorityTower);
        int towerCountMessageValue = -1;
        
        if (category.equals(TOWER_CATEGORY_MONEY)) {
            towerCountMessageValue = updateMoneyTowerCount();
        } else if (category.equals(TOWER_CATEGORY_PAINT)) {
            towerCountMessageValue = updatePaintTowerCount();
        } else if (category.equals(TOWER_CATEGORY_DEFENSE)) {
            towerCountMessageValue = updateDefenseTowerCount();
        }
        
        // Broadcast tower count update to nearby towers immediately after updating counts
        // This ensures towers receive the updated count and can rebroadcast to all towers
        if (towerCountMessageValue >= 6000 && towerCountMessageValue < 9000) {
            broadcastTowerCountUpdateSafely(rc, towerCountMessageValue, soldierID, priorityTower);
        }
    }

    /**
     * Helper function: determinePostCompletionMessage
     * Determines and sends the appropriate message after tower completion based on chip state.
     * 
     * @param rc The RobotController instance
     * @param chipsAfterCompletion Chip count after tower completion (injected parameter)
     * @param soldierID The ID of the soldier for logging
     * @param roundNum The current round number for logging
     * @param targetLoc The target location where the tower was built
     */
    private static void determinePostCompletionMessage(RobotController rc, int chipsAfterCompletion, int soldierID, int roundNum, MapLocation targetLoc) throws GameActionException {
        System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " completed tower at " + targetLoc + " - chips after completion: " + chipsAfterCompletion);
        System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " @ Round " + roundNum + " ✓ TOWER COMPLETED at " + targetLoc + " | chips after completion: " + chipsAfterCompletion);
        
        if (chipsAfterCompletion >= 1000) {
            // Chips still >= 1000 after completion - send TOWER_BUILT (skip SAVE_CHIPS)
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " chips >= 1000 (" + chipsAfterCompletion + "), sending TOWER_BUILT signal");
            broadcastTowerBuiltSignal(rc);
        } else {
            // Chips dropped below 1000 after completion - send SAVE_CHIPS (skip TOWER_BUILT)
            System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " chips dropped below 1000 after completion - sending SAVE_CHIPS instead");
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " chips < 1000 (" + chipsAfterCompletion + "), sending SAVE_CHIPS instead of TOWER_BUILT");
            broadcastSaveChipsSignal(rc);
        }
    }

    /** New Soldier Function 8: monitorChipsAndCompleteTower
     * Monitors chip count after painting is complete and calls completeTowerPattern()
     * only when chips >= 1000 (construction requirement) and canCompleteTowerPattern() returns true.
     * After successful completion, sends TOWER_BUILT message (3333) to nearby towers using sendMessage(),
     * which will then rebroadcast it to all towers. This ensures continuous monitoring of chips until the threshold is met.
     * 
     * Message Cleanup Logic: After tower completion, checks chip state:
     * - If chips >= 1000: Sends TOWER_BUILT (skip SAVE_CHIPS)
     * - If chips < 1000: Sends SAVE_CHIPS (skip TOWER_BUILT)
     * This prevents conflicting signals in the same turn.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     */
    public static void monitorChipsAndCompleteTower(RobotController rc, MapLocation targetLoc) throws GameActionException {
        // First check if painting is complete
        if (!isPaintingComplete(rc, targetLoc)) {
            // Painting is not complete - don't check chips yet
            return;
        }
        
        // Painting is complete - check chip count
        int chips = rc.getChips();
        int soldierID = rc.getID();
        int roundNum = rc.getRoundNum();
        System.out.println("[SOLDIER #" + soldierID + " @ RND " + roundNum + "] CHECKING CHIPS: Current Chips: " + chips + ". Waiting for 1000 (construction requirement).");
        
        // Only complete tower if chips >= 1000 (construction requirement)
        if (chips >= 1000) {
            // Attempt to complete the tower
            UnitType builtTower = attemptTowerCompletion(rc, targetLoc, chips);
            
            if (builtTower != null) {
                // Tower was built - update counts and send appropriate message
                updateTowerCounts(rc, builtTower, soldierID);
                
                // Check chip state after completion and send appropriate message
                int chipsAfterCompletion = rc.getChips();
                determinePostCompletionMessage(rc, chipsAfterCompletion, soldierID, roundNum, targetLoc);
            } else {
                // Can't complete tower yet (e.g., action not ready)
                System.out.println("Painting complete, chips >= 1000, but cannot complete tower pattern yet");
                System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " painting complete, chips >= 1000, but cannot complete tower pattern yet (action not ready?)");
            }
        } else {
            // Painting complete but chips < 1000 - continue monitoring
            // Send SAVE_CHIPS signal to ensure towers continue saving chips
            System.out.println("Painting complete, but chips (" + chips + ") < 1000. Continuing to monitor...");
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " painting complete but chips < 1000 (" + chips + "), sending SAVE_CHIPS signal");
            broadcastSaveChipsSignal(rc);
        }
    }
}