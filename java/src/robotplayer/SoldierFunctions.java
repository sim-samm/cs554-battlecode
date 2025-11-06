package robotplayer;

// Battlecode stuff
import battlecode.common.*;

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
     * Filters out ruins that already have towers built on them using rc.senseRobotAtLocation().
     * Returns the MapLocation of the closest unoccupied ruin based on minimum distance squared.
     * 
     * @param rc The RobotController instance
     * @return MapLocation of the closest visible unoccupied ruin, or null if no unoccupied ruins are visible
     */
    public static MapLocation findClosestRuin(RobotController rc) throws GameActionException {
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
                // Check if ruin is occupied: only consider ruins where senseRobotAtLocation returns null
                // This filters out ruins that already have towers built on them
                RobotInfo robotAtLocation = rc.senseRobotAtLocation(ruinLoc);
                if (robotAtLocation == null) {
                    // Ruin is unoccupied - valid target for tower construction
                    int distanceSquared = myLoc.distanceSquaredTo(ruinLoc);
                    if (distanceSquared < minDistanceSquared) {
                        minDistanceSquared = distanceSquared;
                        closestRuin = ruinLoc;
                    }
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
                
                // Check if ruin is occupied: only consider ruins where senseRobotAtLocation returns null
                // This filters out ruins that already have towers built on them
                RobotInfo robotAtLocation = rc.senseRobotAtLocation(ruinLoc);
                if (robotAtLocation == null) {
                    // Ruin is unoccupied - valid target for tower construction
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

    /** New Soldier Function 3: attackNearestEnemy
     * The purpose of this function is to let the soldier robot 
     * to actively seek out and attack the nearest enemy robot if no ruins are present.
    */
    public static void attackNearestEnemy(RobotController rc) throws GameActionException{
        // Sense all nearby enemy robots
        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        //test
        System.out.println("attackNearestEnemy called. Enemies found: " + enemies.length);
        //end test
        if (enemies.length == 0) {
        // No enemies nearby, nothing to attack
        //test
        System.out.println("No enemies nearby.");
        //end test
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
        }
    }

    /** New Soldier Function 4: findNearestTower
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
     * when the team's chips are below 1000 (the cost of a Level 1 Tower).
     * This signal indicates to towers that they should pause robot production
     * and save chips for the 1000 chip cost.
     * 
     * @param rc The RobotController instance
     */
    public static void broadcastSaveChipsSignal(RobotController rc) throws GameActionException {
        // Check if chips are below threshold (1000 chips = cost of Level 1 Tower)
        if (rc.getChips() >= 1000) {
            return; // No need to save chips if we already have enough
        }
        
        // Find the nearest tower
        RobotInfo nearestTower = findNearestTower(rc);
        
        // If a tower is found and we can send a message, send the "Save Chips" signal
        if (nearestTower != null) {
            MapLocation towerLoc = nearestTower.location;
            int saveChipsMessageValue = 1111; // Reserved value for "Save Chips" signal
            
            if (rc.canSendMessage(towerLoc, saveChipsMessageValue)) {
                rc.sendMessage(towerLoc, saveChipsMessageValue);
                System.out.println("Sent 'Save Chips' signal to tower at " + towerLoc);
            }
        }
    }

    /** New Soldier Function 6: isPaintingComplete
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

    /** New Soldier Function 7: monitorChipsAndCompleteTower
     * Monitors chip count after painting is complete and calls completeTowerPattern()
     * only when chips >= 1000 and canCompleteTowerPattern() returns true.
     * This ensures continuous monitoring of chips until the threshold is met.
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
        
        // Only complete tower if chips >= 1000
        if (chips >= 1000) {
            // Check if we can complete the tower pattern
            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)) { // try to build a paint tower
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
                rc.setTimelineMarker("Tower built", 0, 255, 0);
                System.out.println("Built a paint tower at " + targetLoc + "!");
                
                // Broadcast "Save Chips" signal if needed
                broadcastSaveChipsSignal(rc);
            } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc)) { // try to build a money tower
                rc.completeTowerPattern(UnitType.LEVEL_ONE_MONEY_TOWER, targetLoc);
                rc.setTimelineMarker("Tower built", 0, 255, 255);
                System.out.println("Built a money tower at " + targetLoc + "!");
                
                // Broadcast "Save Chips" signal if needed
                broadcastSaveChipsSignal(rc);
            } else if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, targetLoc)) { // try to build a defense tower
                rc.completeTowerPattern(UnitType.LEVEL_ONE_DEFENSE_TOWER, targetLoc);
                rc.setTimelineMarker("Tower built", 255, 255, 0);
                System.out.println("Built a defense tower at " + targetLoc + "!");
                
                // Broadcast "Save Chips" signal if needed
                broadcastSaveChipsSignal(rc);
            
            } else {
                // Can't complete tower yet (e.g., action not ready)
                System.out.println("Painting complete, chips >= 1000, but cannot complete tower pattern yet");
            }
        
        } else {
            // Painting complete but chips < 1000 - continue monitoring
            System.out.println("Painting complete, but chips (" + chips + ") < 1000. Continuing to monitor...");
        }
    }
}
