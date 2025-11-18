package robotplayer.soldier;

import battlecode.common.*;

/**
 * Handles movement and navigation logic for soldiers.
 * Implements Bug Zero style obstacle evasion and pathfinding.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierMovement {

    /**
     * The purpose for this function is let the soldier robot to make smart move toward to target
     * instead of doing a random movement.
     * 
     * Implements Bug Zero style obstacle evasion:
     * - Attempts to move directly toward target (D_Goal)
     * - If blocked, rotates 45 degrees to find adjacent evasion direction (D_Evasion)
     * - Executes one-step evasion, then re-attempts goal direction next turn
     * 
     * @param rc The RobotController instance
     * @param target The location to move toward
     * @param directions Array of all possible directions for movement
     */
    public static void moveToObjective(RobotController rc, MapLocation target, Direction[] directions) throws GameActionException {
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

    /**
     * Helper function: moveTowardEnemyOrExplore
     * Moves toward an enemy if provided, otherwise explores randomly.
     * 
     * @param rc The RobotController instance
     * @param directions Array of all possible directions for movement
     * @param nearestEnemy The nearest enemy to move toward, or null to explore
     */
    static void moveTowardEnemyOrExplore(RobotController rc, Direction[] directions, RobotInfo nearestEnemy) throws GameActionException {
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

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierMovement() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

