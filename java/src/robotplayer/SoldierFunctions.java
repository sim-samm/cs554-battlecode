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
        // begin of test
        System.out.println("moveToObjective called. Current: " + currentLoc + ", Target: " + target);
        //end of test
        
        // Precondition: Already at the target location
        if (currentLoc.equals(target)) {
            //start test
            System.out.println("Already at target location: " + target);
            //end test
            return;
        }
        
        // Step 1 & 2: Attempt to move directly toward the target (D_Goal)
        Direction dir = currentLoc.directionTo(target); 
        if (rc.canMove(dir)) {
            // Moving directly toward target in direction: D_Goal
            System.out.println("Moving directly toward target in direction: " + dir);
            rc.move(dir);
            return;
        }
        
        // Step 2: System confirms D_Goal movement is blocked
        // Step 3: Initiate obstacle evasion by checking an adjacent direction (D_Evasion)
        // Rotate 45 degrees left to find adjacent evasion direction
        Direction evasionDir = dir.rotateLeft();
        
        // Step 4: Check if D_Evasion movement is possible
        if (rc.canMove(evasionDir)) {
            // Step 5: Execute the evasion move
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            // Step 6: Movement executed and cooldown applied by Battlecode engine
            // Step 7: Next turn will re-attempt D_Goal (natural flow - moveToObjective called each turn)
            return;
        }
        
        // If left rotation is blocked, try right rotation (45 degrees right)
        evasionDir = dir.rotateRight();
        if (rc.canMove(evasionDir)) {
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            return;
        }
        
        // If both adjacent directions are blocked, fall back to best alternative direction
        // This handles edge cases where immediate evasion isn't possible
        int bestDist = currentLoc.distanceSquaredTo(target);
        Direction bestDir = null;
        for (Direction altDir : directions) {
            MapLocation nextLoc = currentLoc.add(altDir);
            int dist = nextLoc.distanceSquaredTo(target);
            if (rc.canMove(altDir) && dist < bestDist) {
                bestDist = dist;
                bestDir = altDir;
            }
        }
        if (bestDir != null) {
            System.out.println("Both adjacent directions blocked. Moving in best alternative direction: " + bestDir);
            rc.move(bestDir);
        } else {
            System.out.println("No valid move found this turn.");
        }
        // If no move is possible, do nothing this turn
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
        MapLocation myLoc = rc.getLocation();
        MapLocation closestRuin = null;
        int minDistanceSquared = Integer.MAX_VALUE;
        
        // Try using senseNearbyRuins() first (per requirement)
        try {
            // Attempt to use senseNearbyRuins() - this may return MapLocation[] or similar
            // If the method doesn't exist, we'll catch and fall back
            MapLocation[] nearbyRuins = rc.senseNearbyRuins(-1);
            
            // Compare all ruins to find the closest unoccupied one
            for (MapLocation ruinLoc : nearbyRuins) {
                // First check memory - if we know this location has a tower, skip immediately
                if (knownTowerLocations.contains(ruinLoc)) {
                    continue;
                }
                
                // Check if ruin is occupied by an allied tower: filter out ruins with allied towers
                // This ensures we don't target ruins that are already claimed
                if (!isOccupiedByAlliedTower(rc, ruinLoc)) {
                    // Ruin is not occupied by an allied tower - valid target for tower construction
                    int distanceSquared = myLoc.distanceSquaredTo(ruinLoc);
                    if (distanceSquared < minDistanceSquared) {
                        minDistanceSquared = distanceSquared;
                        closestRuin = ruinLoc;
                    }
                } else {
                    // Add to memory so we don't check it again
                    knownTowerLocations.add(ruinLoc);
                }
            }
            
            // If we found ruins via senseNearbyRuins(), return the closest unoccupied one
            if (closestRuin != null) {
                return closestRuin;
            }
        } catch (Exception e) {
            // senseNearbyRuins() may not exist or may have returned empty array
            // Fall through to fallback method using senseNearbyMapInfos()
        }
        
        // Fallback: Use senseNearbyMapInfos() and filter for unoccupied ruins
        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        for (MapInfo tile : nearbyTiles) {
            if (tile.hasRuin()) {
                MapLocation ruinLoc = tile.getMapLocation();
                
                // First check memory - if we know this location has a tower, skip immediately
                if (knownTowerLocations.contains(ruinLoc)) {
                    continue;
                }
                
                // Check if ruin is occupied by an allied tower: filter out ruins with allied towers
                // This ensures we don't target ruins that are already claimed
                if (!isOccupiedByAlliedTower(rc, ruinLoc)) {
                    // Ruin is not occupied by an allied tower - valid target for tower construction
                    int distanceSquared = myLoc.distanceSquaredTo(ruinLoc);
                    if (distanceSquared < minDistanceSquared) {
                        minDistanceSquared = distanceSquared;
                        closestRuin = ruinLoc;
                    }
                } else {
                    // Add to memory so we don't check it again
                    knownTowerLocations.add(ruinLoc);
                }
            }
        }
        
        return closestRuin;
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
        //test
        System.out.println("attackNearestEnemy called. Enemies found: " + enemies.length);
        //end test
        if (enemies.length == 0) {
        // No enemies nearby - explore by moving randomly
        //test
        System.out.println("No enemies nearby. Exploring by moving randomly.");
        //end test
        
        // Move randomly to explore the map
        if (rc.isMovementReady()) {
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
        return;
        }
        // Find the closest enemy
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
        // Attack the closest enemy if possible
        if (nearestEnemy != null && rc.canAttack(nearestEnemy.getLocation())) {
            //test
            System.out.println("Attacking nearest enemy at: " + nearestEnemy.getLocation());
            //end test
            rc.attack(nearestEnemy.getLocation());
        } else{
            System.out.println("Nearest enemy not in attack range.");
            // Move toward the enemy if we can't attack yet
            if (nearestEnemy != null && rc.isMovementReady()) {
                Direction dirToEnemy = myLoc.directionTo(nearestEnemy.getLocation());
                if (rc.canMove(dirToEnemy)) {
                    rc.move(dirToEnemy);
                }
            }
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
            UnitType type = ally.type;
            
            // Check if this is a tower type
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            
            if (isTower) {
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
        UnitType type = robotAtLocation.type;
        boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                        type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                        type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                        type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                        type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                        type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                        type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                        type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                        type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
        
        return isTower;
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
            UnitType type = robot.type;
            
            // Check if this is a tower type
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            
            if (isTower) {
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
        
        // Find all nearby towers and send the "Save Chips" signal to each
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyRobots == null) {
            return;
        }
        
        int saveChipsMessageValue = 1111; // Reserved value for "Save Chips" signal
        int messagesSent = 0;
        
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            
            // Check if this is a tower type (Paint, Money, or Defense towers at all levels)
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            
            if (isTower) {
                MapLocation towerLoc = robot.location;
                int towerID = robot.getID();
                int soldierID = rc.getID();
                MapLocation soldierLoc = rc.getLocation();
                if (rc.canSendMessage(towerLoc, saveChipsMessageValue)) {
                    int bytecodeBefore = Clock.getBytecodeNum();
                    rc.sendMessage(towerLoc, saveChipsMessageValue);
                    int bytecodeAfter = Clock.getBytecodeNum();
                    int bytecodeUsed = bytecodeAfter - bytecodeBefore;
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[SAVE_CHIPS] Soldier #" + soldierID + " at " + soldierLoc + " broadcasted SAVE_CHIPS (value: " + saveChipsMessageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
                    messagesSent++;
                } else {
                    int bytecodeAtCheck = Clock.getBytecodeNum();
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[SAVE_CHIPS] Soldier #" + soldierID + " at " + soldierLoc + " cannot send SAVE_CHIPS (value: " + saveChipsMessageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
                }
            }
        }
        
        int totalTowersFound = 0;
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            if (isTower) totalTowersFound++;
        }
        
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
        // Find all nearby towers and send the "Tower Built" signal to each
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyRobots == null) {
            return;
        }
        
        int towerBuiltMessageValue = 3333; // Reserved value for "Tower Built" signal
        int messagesSent = 0;
        int soldierID = rc.getID();
        MapLocation soldierLoc = rc.getLocation();
        
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            
            // Check if this is a tower type (Paint, Money, or Defense towers at all levels)
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            
            if (isTower) {
                MapLocation towerLoc = robot.location;
                int towerID = robot.getID();
                if (rc.canSendMessage(towerLoc, towerBuiltMessageValue)) {
                    int bytecodeBefore = Clock.getBytecodeNum();
                    rc.sendMessage(towerLoc, towerBuiltMessageValue);
                    int bytecodeAfter = Clock.getBytecodeNum();
                    int bytecodeUsed = bytecodeAfter - bytecodeBefore;
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " at " + soldierLoc + " sent TOWER_BUILT (value: " + towerBuiltMessageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
                    messagesSent++;
                } else {
                    int bytecodeAtCheck = Clock.getBytecodeNum();
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " at " + soldierLoc + " cannot send TOWER_BUILT (value: " + towerBuiltMessageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
                }
            }
        }
        
        int totalTowersFound = 0;
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            if (isTower) totalTowersFound++;
        }
        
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
    public static void broadcastTowerCountUpdate(RobotController rc, int messageValue) throws GameActionException {
        // Find all nearby towers and send the count update message to each
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyRobots == null) {
            return;
        }
        
        int messagesSent = 0;
        int soldierID = rc.getID();
        MapLocation soldierLoc = rc.getLocation();
        
        // Determine tower type from message value for logging
        String towerType = "UNKNOWN";
        if (messageValue >= 6000 && messageValue < 7000) {
            towerType = "MONEY";
        } else if (messageValue >= 7000 && messageValue < 8000) {
            towerType = "PAINT";
        } else if (messageValue >= 8000 && messageValue < 9000) {
            towerType = "DEFENSE";
        }
        
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            
            // Check if this is a tower type (Paint, Money, or Defense towers at all levels)
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            
            if (isTower) {
                MapLocation towerLoc = robot.location;
                int towerID = robot.getID();
                if (rc.canSendMessage(towerLoc, messageValue)) {
                    int bytecodeBefore = Clock.getBytecodeNum();
                    rc.sendMessage(towerLoc, messageValue);
                    int bytecodeAfter = Clock.getBytecodeNum();
                    int bytecodeUsed = bytecodeAfter - bytecodeBefore;
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " sent " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " - Bytecode: " + bytecodeAfter + "/" + bytecodeLimit + " (used: " + bytecodeUsed + ")");
                    messagesSent++;
                } else {
                    int bytecodeAtCheck = Clock.getBytecodeNum();
                    int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
                    System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " at " + soldierLoc + " cannot send " + towerType + " Tower count update (value: " + messageValue + ") to Tower #" + towerID + " at " + towerLoc + " (canSendMessage=false) - Bytecode: " + bytecodeAtCheck + "/" + bytecodeLimit);
                }
            }
        }
        
        int totalTowersFound = 0;
        for (RobotInfo robot : nearbyRobots) {
            UnitType type = robot.type;
            boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                            type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                            type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                            type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                            type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                            type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                            type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                            type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
            if (isTower) totalTowersFound++;
        }
        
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
        // If 2 or more enemies are within ENEMY_DETECTION_RADIUS_SQUARED of the ruin location,
        // prioritize Defense Tower to protect the perimeter
        int enemiesNearRuin = countEnemiesNearRuin(rc, ruinLoc, ENEMY_DETECTION_RADIUS_SQUARED);
        if (enemiesNearRuin >= 2) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        
        // Economic logic: Count existing towers to determine resource balance
        // Use global counts from messages when available, fall back to local counts
        int localMoneyTowers = countTowerType(rc, UnitType.LEVEL_ONE_MONEY_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_TWO_MONEY_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_THREE_MONEY_TOWER);
        int localPaintTowers = countTowerType(rc, UnitType.LEVEL_ONE_PAINT_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_TWO_PAINT_TOWER) +
                              countTowerType(rc, UnitType.LEVEL_THREE_PAINT_TOWER);
        int localDefenseTowers = countTowerType(rc, UnitType.LEVEL_ONE_DEFENSE_TOWER) +
                                countTowerType(rc, UnitType.LEVEL_TWO_DEFENSE_TOWER) +
                                countTowerType(rc, UnitType.LEVEL_THREE_DEFENSE_TOWER);
        
        // Use global counts when available (from message-based tracking), otherwise use local counts
        // This ensures soldiers have accurate global tower counts for proper ratio balancing
        // Global counts are initialized to starting state (Money=1, Paint=1, Defense=0) and updated via messages
        int globalMoneyTowers = RobotPlayer.getGlobalMoneyTowerCount();
        int globalPaintTowers = RobotPlayer.getGlobalPaintTowerCount();
        int globalDefenseTowers = RobotPlayer.getGlobalDefenseTowerCount();
        
        // Use maximum of global and local counts to ensure we don't underestimate
        // Global counts are more accurate for coordination, but local counts ensure we see nearby towers
        // Global counts are initialized to >= 0, but defensive check handles edge cases
        int moneyTowers = Math.max(localMoneyTowers, globalMoneyTowers >= 0 ? globalMoneyTowers : 0);
        int paintTowers = Math.max(localPaintTowers, globalPaintTowers >= 0 ? globalPaintTowers : 0);
        int defenseTowers = Math.max(localDefenseTowers, globalDefenseTowers >= 0 ? globalDefenseTowers : 0);
        
        int totalTowers = moneyTowers + paintTowers + defenseTowers;
        
        // Priority 1: Early game logic (replaces zero checks)
        // In early game (totalTowers < 4), check for enemies FIRST before falling back to economic growth
        // This allows defense towers to be built when enemies are present, even in early game
        // Account for starting 2 towers, so threshold of 4 means "2 new towers built"
        if (totalTowers < EARLY_GAME_LIMIT) {
            // Check for any enemies near the ruin - if present, prioritize defense even in early game
            // This overrides the economic-only logic when there's an immediate threat
            if (enemiesNearRuin >= 1) {
                return UnitType.LEVEL_ONE_DEFENSE_TOWER;
            }
            
            // No immediate threat - proceed with economic growth logic
            if (moneyTowers < paintTowers) {
                // Money is behind - build Money Tower
                return UnitType.LEVEL_ONE_MONEY_TOWER;
            } else if (paintTowers < moneyTowers) {
                // Paint is behind - build Paint Tower
                return UnitType.LEVEL_ONE_PAINT_TOWER;
            } else {
                // Tie: Favor Paint Tower when counts are equal to prevent Money bias
                // This ensures balanced economic foundation (aiming for 1:1 or 5:3 ratio)
                return UnitType.LEVEL_ONE_PAINT_TOWER;
            }
        }
        
        // Priority 2: Defense Tower percentage check (MOVED UP from Priority 3)
        // Ensure at least 20% of towers are Defense Towers for perimeter defense
        // This check runs before economic ratio checks to prioritize proactive defense
        // Check: defenseTowers < requiredDefense using ceiling function (totalTowers + 4) / 5
        // This ensures the check triggers correctly when totalTowers < 5 (e.g., 4 towers → requiredDefense = 1)
        int requiredDefense = (totalTowers + 4) / DEFENSE_TOWER_PERCENTAGE_DENOMINATOR; // Ceiling function
        if (defenseTowers < requiredDefense) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        
        // Priority 3: Resource balance with ratios (1.5x threshold using integer math)
        // If paint towers are critically low (paintTowers * 3 < moneyTowers * 2),
        // prioritize Paint Tower to balance economy
        if (paintTowers * 3 < moneyTowers * 2) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
        
        // If money towers are critically low (moneyTowers * 3 < paintTowers * 2),
        // prioritize Money Tower to balance economy
        if (moneyTowers * 3 < paintTowers * 2) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        }
        
        // Priority 4: Default alternation (only when ratios are balanced)
        // When resources are balanced and Defense percentage is met,
        // favor Paint Tower when counts are equal to prevent Money bias
        // This serves as the ultimate tie-breaker when all specific needs are satisfied
        if (moneyTowers == paintTowers) {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Favor Paint when equal
        } else if (moneyTowers < paintTowers) {
            return UnitType.LEVEL_ONE_MONEY_TOWER; // Money is behind
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Paint is behind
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
            // Check if we can complete the tower pattern
            boolean towerBuilt = false;
            
            // Use strategic tower building priority: Defense (enemy threat) → Money/Paint (economy balance)
            UnitType priorityTower = getTowerBuildingPriority(rc, targetLoc);
            
            // Only build the priority tower type - no fallback logic
            if (rc.canCompleteTowerPattern(priorityTower, targetLoc)) {
                rc.completeTowerPattern(priorityTower, targetLoc);
                towerBuilt = true;
                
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
            }
            
            if (towerBuilt) {
                // Update global tower counts immediately when a tower is built
                // This ensures accurate counts for future tower building decisions
                int towerCountMessageValue = -1;
                if (priorityTower == UnitType.LEVEL_ONE_MONEY_TOWER || 
                    priorityTower == UnitType.LEVEL_TWO_MONEY_TOWER || 
                    priorityTower == UnitType.LEVEL_THREE_MONEY_TOWER) {
                    int currentMoneyCount = RobotPlayer.getGlobalMoneyTowerCount();
                    RobotPlayer.globalMoneyTowerCount = (currentMoneyCount >= 0 ? currentMoneyCount : 0) + 1;
                    // Calculate message value: 6000 + updated count
                    towerCountMessageValue = 6000 + RobotPlayer.getGlobalMoneyTowerCount();
                } else if (priorityTower == UnitType.LEVEL_ONE_PAINT_TOWER || 
                          priorityTower == UnitType.LEVEL_TWO_PAINT_TOWER || 
                          priorityTower == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    int currentPaintCount = RobotPlayer.getGlobalPaintTowerCount();
                    RobotPlayer.globalPaintTowerCount = (currentPaintCount >= 0 ? currentPaintCount : 0) + 1;
                    // Calculate message value: 7000 + updated count
                    towerCountMessageValue = 7000 + RobotPlayer.getGlobalPaintTowerCount();
                } else if (priorityTower == UnitType.LEVEL_ONE_DEFENSE_TOWER || 
                          priorityTower == UnitType.LEVEL_TWO_DEFENSE_TOWER || 
                          priorityTower == UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                    int currentDefenseCount = RobotPlayer.getGlobalDefenseTowerCount();
                    RobotPlayer.globalDefenseTowerCount = (currentDefenseCount >= 0 ? currentDefenseCount : 0) + 1;
                    // Calculate message value: 8000 + updated count
                    towerCountMessageValue = 8000 + RobotPlayer.getGlobalDefenseTowerCount();
                }
                
                // Broadcast tower count update to nearby towers immediately after updating counts
                // This ensures towers receive the updated count and can rebroadcast to all towers
                if (towerCountMessageValue >= 6000 && towerCountMessageValue < 9000) {
                    try {
                        broadcastTowerCountUpdate(rc, towerCountMessageValue);
                        System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " broadcasted tower count update (value: " + towerCountMessageValue + ") after building " + priorityTower);
                    } catch (Exception e) {
                        System.out.println("[TOWER_COUNT_UPDATE] Soldier #" + soldierID + " failed to broadcast tower count update: " + e.getMessage());
                    }
                }
                
                // Message Cleanup Logic: Check chip state after completion and send appropriate message
                // Check chip state after tower completion
                int chipsAfterCompletion = rc.getChips();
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