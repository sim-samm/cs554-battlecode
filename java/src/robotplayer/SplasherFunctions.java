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
     * Find the best attack target for AoE splash attack
     */
    public static MapLocation findBestAttackTarget(RobotController rc) throws GameActionException {
        MapLocation bestTarget = null;
        int bestScore = 0;
        
        // Look for enemy towers within attack range (2 units)
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(SPLASHER_ATTACK_RANGE, rc.getTeam().opponent());
        
        for (RobotInfo enemy : nearbyEnemies) {
            if (enemy.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                
                // Calculate how many enemies would be hit by AoE
                int score = calculateAoEScore(rc, enemy.location);
                if (score > bestScore) {
                    bestScore = score;
                    bestTarget = enemy.location;
                }
            }
        }
        
        // If no towers found, look for any enemies
        if (bestTarget == null) {
            for (RobotInfo enemy : nearbyEnemies) {
                int score = calculateAoEScore(rc, enemy.location);
                if (score > bestScore) {
                    bestScore = score;
                    bestTarget = enemy.location;
                }
            }
        }
        
        return bestTarget;
    }

    /**
     * Calculate the score for attacking a specific location (how many enemies in AoE)
     */
    public static int calculateAoEScore(RobotController rc, MapLocation target) throws GameActionException {
        int score = 0;
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(target, SPLASHER_AOE_RADIUS_SQUARED, rc.getTeam().opponent());
        
        for (RobotInfo enemy : nearbyEnemies) {
            // Prioritize towers
            if (enemy.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                score += 3; // Higher weight for towers
            } else {
                score += 1; // Regular weight for other units
            }
        }
        
        return score;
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
}
