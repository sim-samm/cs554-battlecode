package robotplayer;

import java.util.Random;

// Battlecode stuff
import battlecode.common.*;

public class SplasherFunctions {


        /**
     * We will use this variable to count the number of turns this robot has been alive.
     * You can use static variables like this to save any information you want. Keep in mind that even though
     * these variables are static, in Battlecode they aren't actually shared between your robots.
     */
    static int turnCount = 0;

    // Splasher-specific constants using official GameConstants
    static final int SPLASHER_ATTACK_COST = 50;
    static final int SPLASHER_ATTACK_COOLDOWN = 50;
    static final int SPLASHER_ATTACK_RANGE = 2; // 2 units (not √8)
    static final int SPLASHER_AOE_RADIUS_SQUARED = GameConstants.SPLASHER_ATTACK_AOE_RADIUS_SQUARED;
    static final int SPLASHER_OVERPAINT_RADIUS_SQUARED = GameConstants.SPLASHER_ATTACK_ENEMY_PAINT_RADIUS_SQUARED;
    static final int MICRO_RANGE_SQUARED = 8; // Micro range for candidate generation
    static final int SPLASHER_DAMAGE = 100;
    static final int SPLASHER_VISION_RADIUS_SQUARED = 20; // √20 units
    static final int SPLASHER_PAINT_CAPACITY = 300;
    static final int LOW_PAINT_THRESHOLD = 50; // Below 50% triggers penalties
    static final int BYTECODE_LIMIT = GameConstants.ROBOT_BYTECODE_LIMIT;
    static final int MOVEMENT_COOLDOWN = GameConstants.MOVEMENT_COOLDOWN;
    static final int COOLDOWN_LIMIT = GameConstants.COOLDOWN_LIMIT;


    /**
     * A random number generator.
     * We will use this RNG to make some random moves. The Random class is provided by the java.util.Random
     * import at the top of this file. Here, we *seed* the RNG with a constant number (6147); this makes sure
     * we get the same sequence of numbers every time this code is run. This is very useful for debugging!
     */
    static final Random rng = new Random(6147);


    /** Array containing all the possible movement directions. */
    static final Direction[] directions = {
        Direction.NORTH,
        Direction.NORTHEAST,
        Direction.EAST,
        Direction.SOUTHEAST,
        Direction.SOUTH,
        Direction.SOUTHWEST,
        Direction.WEST,
        Direction.NORTHWEST,
    };


    /**
     * Counts enemy-painted tiles within the override radius (r²=2) of a target location.
     * @param rc RobotController instance
     * @param targetLocation The location to check around
     * @return Count of tiles with enemy paint (ENEMY_PRIMARY or ENEMY_SECONDARY)
     */
    private static int countEnemyPaintInOverrideRadius(RobotController rc, MapLocation targetLocation) throws GameActionException {
        MapInfo[] tiles = rc.senseNearbyMapInfos(targetLocation, SPLASHER_OVERPAINT_RADIUS_SQUARED);
        if (tiles == null) {
            return 0;
        }
        int count = 0;
        for (MapInfo tile : tiles) {
            if (tile != null) {
                PaintType paint = tile.getPaint();
                if (paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Counts empty tiles within the full AoE radius (r²=4) of a target location.
     * @param rc RobotController instance
     * @param targetLocation The location to check around
     * @return Count of tiles with EMPTY paint
     */
    private static int countEmptyTilesInAoE(RobotController rc, MapLocation targetLocation) throws GameActionException {
        MapInfo[] tiles = rc.senseNearbyMapInfos(targetLocation, SPLASHER_AOE_RADIUS_SQUARED);
        if (tiles == null) {
            return 0;
        }
        int count = 0;
        for (MapInfo tile : tiles) {
            if (tile != null) {
                PaintType paint = tile.getPaint();
                if (paint == PaintType.EMPTY) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Calculates the minimum distance squared to any enemy SRP center.
     * @param location The location to measure from
     * @param enemySRPs Array of enemy SRP center locations (may be null)
     * @return Minimum distance squared, or Integer.MAX_VALUE if no SRPs provided
     */
    private static int getDistanceToNearestSRP(MapLocation location, MapLocation[] enemySRPs) {
        if (enemySRPs == null || enemySRPs.length == 0) {
            return Integer.MAX_VALUE;
        }
        
        int minDistance = Integer.MAX_VALUE;
        for (MapLocation srp : enemySRPs) {
            if (srp != null) {
                int distance = location.distanceSquaredTo(srp);
                if (distance < minDistance) {
                    minDistance = distance;
                }
            }
        }
        return minDistance;
    }

    /**
     * Find the best attack target for AoE splash attack
     * Delegates to overloaded version with null SRPs for backward compatibility.
     */
    public static MapLocation findBestAttackTarget(RobotController rc) throws GameActionException {
        return findBestAttackTarget(rc, null);
    }

    /**
     * Find the best attack target for AoE splash attack based on enemy paint override.
     * Prioritizes locations that maximize enemy paint override in r²=2.
     * 
     * @param rc RobotController instance
     * @param enemySRPs Optional array of enemy SRP center locations for tiebreaking
     * @return Best attack location, or null if no valid targets found
     */
    public static MapLocation findBestAttackTarget(RobotController rc, MapLocation[] enemySRPs) throws GameActionException {
        MapLocation myLoc = rc.getLocation();
        
        // Generate candidate locations within micro range (r²=8)
        MapLocation[] candidates = rc.getAllLocationsWithinRadiusSquared(myLoc, MICRO_RANGE_SQUARED);
        
        // Handle null or empty candidates
        if (candidates == null || candidates.length == 0) {
            return null;
        }
        
        MapLocation bestTarget = null;
        int bestEnemyPaintCount = -1;
        int bestEmptyTileCount = -1;
        int bestSRPDistance = Integer.MAX_VALUE;
        int bestDistanceToSplasher = Integer.MAX_VALUE;
        
        // Evaluate each candidate location
        for (MapLocation candidate : candidates) {
            // Filter: must be attackable
            if (!rc.canAttack(candidate)) {
                continue;
            }
            
            // Primary metric: Count enemy paint in r²=2
            int enemyPaintCount = countEnemyPaintInOverrideRadius(rc, candidate);
            
            // If this location has more enemy paint, it's the new best
            if (enemyPaintCount > bestEnemyPaintCount) {
                bestTarget = candidate;
                bestEnemyPaintCount = enemyPaintCount;
                bestEmptyTileCount = countEmptyTilesInAoE(rc, candidate);
                bestSRPDistance = getDistanceToNearestSRP(candidate, enemySRPs);
                bestDistanceToSplasher = myLoc.distanceSquaredTo(candidate);
            }
            // Tiebreaker 1: If enemy paint counts are equal, check SRP proximity
            else if (enemyPaintCount == bestEnemyPaintCount && enemyPaintCount > 0) {
                int srpDistance = getDistanceToNearestSRP(candidate, enemySRPs);
                
                // If this location is closer to an SRP, it's better
                if (srpDistance < bestSRPDistance) {
                    bestTarget = candidate;
                    bestEmptyTileCount = countEmptyTilesInAoE(rc, candidate);
                    bestSRPDistance = srpDistance;
                    bestDistanceToSplasher = myLoc.distanceSquaredTo(candidate);
                }
                // Tiebreaker 2: If SRP distances are also equal (or no SRPs), maximize empty tiles
                else if (srpDistance == bestSRPDistance) {
                    int emptyTileCount = countEmptyTilesInAoE(rc, candidate);
                    if (emptyTileCount > bestEmptyTileCount) {
                        bestTarget = candidate;
                        bestEmptyTileCount = emptyTileCount;
                        bestDistanceToSplasher = myLoc.distanceSquaredTo(candidate);
                    }
                }
            }
            // Threshold T case: When all candidates have 0 enemy paint, maximize expansion
            else if (enemyPaintCount == bestEnemyPaintCount && enemyPaintCount == 0) {
                int emptyTileCount = countEmptyTilesInAoE(rc, candidate);
                int distanceToSplasher = myLoc.distanceSquaredTo(candidate);
                
                // Prioritize empty tile count
                if (emptyTileCount > bestEmptyTileCount) {
                    bestTarget = candidate;
                    bestEmptyTileCount = emptyTileCount;
                    bestDistanceToSplasher = distanceToSplasher;
                }
                // Tiebreaker: If empty tiles are equal, select closer target
                else if (emptyTileCount == bestEmptyTileCount && distanceToSplasher < bestDistanceToSplasher) {
                    bestTarget = candidate;
                    bestDistanceToSplasher = distanceToSplasher;
                }
            }
        }
        
        return bestTarget;
    }


    /**
     * Check if we should attack the given target
     */
    public static boolean shouldAttack(RobotController rc, MapLocation target) throws GameActionException {
        // Check if we have enough paint
        if (rc.getPaint() < SPLASHER_ATTACK_COST) {
            return false;
        }
        
        // Check if action is ready (cooldown check)
        if (!rc.isActionReady()) {
            return false;
        }
        
        // Check if we can attack the target
        if (!rc.canAttack(target)) {
            return false;
        }
        
        // Check if we can paint the target location
        if (!rc.canPaint(target)) {
            return false;
        }
        
        // Check if target is within range (2 units)
        int distanceSquared = rc.getLocation().distanceSquaredTo(target);
        if (distanceSquared > SPLASHER_ATTACK_RANGE * SPLASHER_ATTACK_RANGE) {
            return false;
        }
        
        return true;
    }

    /**
     * Move toward a target location or explore if no target
     */
    public static void moveTowardTarget(RobotController rc, MapLocation target) throws GameActionException {
        // Check if movement cooldown is below COOLDOWN_LIMIT (as per spec)
        if (rc.getMovementCooldownTurns() >= COOLDOWN_LIMIT) {
            return;
        }
        
        if (target != null) {
            // Move toward the target
            Direction dir = rc.getLocation().directionTo(target);
            if (rc.canMove(dir)) {
                rc.move(dir);
                return;
            }
            
            // If can't move directly, try adjacent directions
            Direction[] adjacentDirs = {dir.rotateLeft(), dir.rotateRight()};
            for (Direction adjDir : adjacentDirs) {
                if (rc.canMove(adjDir)) {
                    rc.move(adjDir);
                    return;
                }
            }
        }
        
        // If no target or can't move toward target, move randomly
        Direction dir = directions[rng.nextInt(directions.length)];
        if (rc.canMove(dir)) {
            rc.move(dir);
        }
    }

    /**
     * Update team communication - send and receive messages
     */
    public static void updateTeamCommunication(RobotController rc) throws GameActionException {
        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            System.out.println("Splasher received message: '#" + m.getSenderID() + " " + m.getBytes());
        }
        
        // Send enemy location information to nearby allies
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(SPLASHER_VISION_RADIUS_SQUARED, rc.getTeam().opponent());
        if (nearbyEnemies.length > 0 && turnCount % 10 == 0) { // Send every 10 turns
            RobotInfo[] nearbyAllies = rc.senseNearbyRobots(SPLASHER_VISION_RADIUS_SQUARED, rc.getTeam());
            for (RobotInfo ally : nearbyAllies) {
                if (rc.canSendMessage(ally.location, nearbyEnemies.length)) {
                    rc.sendMessage(ally.location, nearbyEnemies.length);
                }
            }
        }
    }

    /**
     * Manage paint resources - withdraw from allied towers if needed
     */
    public static void managePaintResources(RobotController rc) throws GameActionException {
        // If paint is low (less than 100), try to withdraw from nearby allied towers
        if (rc.getPaint() < 100) {
            // Check if action cooldown is below COOLDOWN_LIMIT (required for paint transfer)
            if (rc.getActionCooldownTurns() >= COOLDOWN_LIMIT) {
                return;
            }
            
            RobotInfo[] nearbyAllies = rc.senseNearbyRobots(2, rc.getTeam()); // Within √2 range for paint transfer
            
            for (RobotInfo ally : nearbyAllies) {
                // Look for allied towers
                if (ally.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                    ally.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                    ally.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    
                    // Try to withdraw paint (negative amount means withdraw)
                    int withdrawAmount = Math.min(50, SPLASHER_PAINT_CAPACITY - rc.getPaint()); // Don't exceed capacity
                    if (rc.canTransferPaint(ally.location, -withdrawAmount)) {
                        rc.transferPaint(ally.location, -withdrawAmount);
                        System.out.println("Splasher withdrew " + withdrawAmount + " paint from tower");
                        break; // Only withdraw from one tower per turn
                    }
                }
            }
        }
    }

    /**
     * Calculate clumping penalty based on adjacent allied robots
     */
    public static int calculateClumpingPenalty(RobotController rc) throws GameActionException {
        MapLocation currentLoc = rc.getLocation();
        int adjacentAllies = 0;
        
        // Check all 8 adjacent squares for allied robots
        for (Direction dir : directions) {
            MapLocation adjacentLoc = currentLoc.add(dir);
            RobotInfo[] robotsAtLoc = rc.senseNearbyRobots(adjacentLoc, 0, rc.getTeam());
            if (robotsAtLoc.length > 0) {
                adjacentAllies++;
            }
        }
        
        // Clumping penalty is 1 × number of adjacent allied bots
        // Doubled while in enemy territory
        int penalty = adjacentAllies;
        
        // Check if we're in enemy territory (simplified check)
        MapInfo currentTile = rc.senseMapInfo(currentLoc);
        if (currentTile.getPaint().isEnemy()) {
            penalty *= 2; // Doubled in enemy territory
        }
        
        return penalty;
    }

    /**
     * Returns true if the AoE (r²≤4) around the given target contains at least one
     * paintable tile that is NOT already allied primary or secondary paint.
     * Used to prevent wasting 50 paint on fully claimed territory.
     */
    public static boolean isWorthAttacking(RobotController rc, MapLocation target) throws GameActionException {
        MapInfo[] tiles = rc.senseNearbyMapInfos(target, GameConstants.SPLASHER_ATTACK_AOE_RADIUS_SQUARED);
        for (MapInfo info : tiles) {
            if (info.isWall() || info.hasRuin()) {
                continue;
            }
            PaintType paint = info.getPaint();
            if (paint != PaintType.ALLY_PRIMARY && paint != PaintType.ALLY_SECONDARY) {
                return true; // neutral or enemy → worth splashing
            }
        }
        return false; // everything paintable is already ours
    }
}
