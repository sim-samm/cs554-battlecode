package robotplayer;

import battlecode.common.*;
import java.util.Random;

/**
 * Abstract base class for all unit handlers.
 * Provides common functionality like movement and combat that is shared across unit types.
 * 
 * This class implements the UnitHandler interface and provides a foundation for
 * polymorphic unit behavior in the Battlecode game.
 */
public abstract class BaseUnitHandler implements UnitHandler {
    
    /**
     * Array containing all the possible movement directions.
     * Declared as public static final to allow access from static methods in RobotPlayer
     * (e.g., runTower, runMopper) until those are refactored to use handlers.
     * This prevents redundant copies across handler instances, ensuring memory efficiency.
     */
    public static final Direction[] directions = {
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
     * Random number generator instance for each handler.
     * Each robot gets its own RNG instance with seed 6147 for consistent behavior.
     */
    protected final Random rng;
    
    /**
     * Constructor initializes the RNG for this handler instance.
     */
    protected BaseUnitHandler() {
        this.rng = new Random(6147);
    }
    
    /**
     * Moves the robot toward a target location using smart pathfinding.
     * Implements Bug Zero style obstacle evasion:
     * - Attempts to move directly toward target
     * - If blocked, rotates 45 degrees to find adjacent evasion direction
     * - Executes one-step evasion, then re-attempts goal direction next turn
     * 
     * This method is decomposed into smaller helper methods to keep complexity low (CC ≤ 10).
     * 
     * @param rc The RobotController instance
     * @param target The location to move toward
     * @throws GameActionException If movement fails
     */
    protected void moveToObjective(RobotController rc, MapLocation target) throws GameActionException {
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
        if (attemptDirectMovement(rc, goalDirection)) {
            return;
        }
        
        // Step 3: Attempt evasion move (left or right rotation)
        if (attemptEvasionMove(rc, goalDirection)) {
            return; // Evasion move executed successfully
        }
        
        // Step 4: Fall back to best alternative direction
        Direction bestDir = findBestAlternativeDirection(rc, currentLoc, target);
        if (bestDir != null) {
            System.out.println("Both adjacent directions blocked. Moving in best alternative direction: " + bestDir);
            rc.move(bestDir);
        } else {
            System.out.println("No valid move found this turn.");
        }
    }
    
    /**
     * Attempts to move directly toward the goal direction.
     * Helper method to reduce complexity of moveToObjective.
     * 
     * @param rc The RobotController instance
     * @param goalDirection The desired direction toward the target
     * @return true if movement was successful, false otherwise
     * @throws GameActionException If movement fails
     */
    private boolean attemptDirectMovement(RobotController rc, Direction goalDirection) throws GameActionException {
        if (rc.canMove(goalDirection)) {
            System.out.println("Moving directly toward target in direction: " + goalDirection);
            rc.move(goalDirection);
            return true;
        }
        return false;
    }
    
    /**
     * Attempts to move in an evasion direction (left or right rotation) when direct movement is blocked.
     * Helper method to reduce complexity of moveToObjective.
     * 
     * @param rc The RobotController instance
     * @param goalDirection The desired direction toward the target
     * @return true if an evasion move was executed, false otherwise
     * @throws GameActionException If movement fails
     */
    private boolean attemptEvasionMove(RobotController rc, Direction goalDirection) throws GameActionException {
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
     * Finds the best alternative direction when direct movement and evasion are blocked.
     * Helper method to reduce complexity of moveToObjective.
     * 
     * @param rc The RobotController instance
     * @param currentLoc Current location of the robot
     * @param target Target location
     * @return Best direction to move, or null if no valid direction found
     */
    private Direction findBestAlternativeDirection(RobotController rc, MapLocation currentLoc, MapLocation target) {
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
    
    /**
     * Attacks the nearest enemy robot if present, otherwise explores.
     * This method is decomposed into smaller helper methods to keep complexity low (CC ≤ 10).
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If action fails
     */
    protected void attackNearestEnemy(RobotController rc) throws GameActionException {
        // Sense all nearby enemy robots
        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        System.out.println("attackNearestEnemy called. Enemies found: " + (enemies != null ? enemies.length : 0));
        
        // Find the nearest enemy
        RobotInfo nearestEnemy = findNearestEnemy(rc, enemies);
        
        if (nearestEnemy == null) {
            // No enemies nearby - explore by moving randomly
            System.out.println("No enemies nearby. Exploring by moving randomly.");
            moveTowardEnemyOrExplore(rc, null);
            return;
        }
        
        // Attack the closest enemy if possible
        if (rc.canAttack(nearestEnemy.getLocation())) {
            System.out.println("Attacking nearest enemy at: " + nearestEnemy.getLocation());
            rc.attack(nearestEnemy.getLocation());
        } else {
            System.out.println("Nearest enemy not in attack range.");
            // Move toward the enemy if we can't attack yet
            moveTowardEnemyOrExplore(rc, nearestEnemy);
        }
    }
    
    /**
     * Finds the nearest enemy robot from an array of enemies.
     * Helper method to reduce complexity of attackNearestEnemy.
     * 
     * @param rc The RobotController instance
     * @param enemies Array of enemy robots
     * @return RobotInfo of the nearest enemy, or null if no enemies
     */
    private RobotInfo findNearestEnemy(RobotController rc, RobotInfo[] enemies) {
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
     * Moves toward an enemy if provided, otherwise explores randomly.
     * Helper method to reduce complexity of attackNearestEnemy.
     * 
     * @param rc The RobotController instance
     * @param nearestEnemy The nearest enemy to move toward, or null to explore
     * @throws GameActionException If movement fails
     */
    private void moveTowardEnemyOrExplore(RobotController rc, RobotInfo nearestEnemy) throws GameActionException {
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
        Direction randomDir = directions[rng.nextInt(directions.length)];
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
}

