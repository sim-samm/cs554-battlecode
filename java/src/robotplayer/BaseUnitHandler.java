package robotplayer;

import battlecode.common.*;
import robotplayer.soldier.*;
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
     * 
     * This method delegates to the proven soldier movement implementation (Bug Zero style).
     * Subclasses can override this method to provide unit-specific pathfinding optimizations
     * (e.g., Bug Two, Unrolled BFS) if needed for competitive performance.
     * 
     * Note: Bug Zero pathfinding can get stuck in loops. Consider overriding with
     * Bug Two or more sophisticated algorithms for units requiring guaranteed pathfinding.
     * 
     * @param rc The RobotController instance
     * @param target The location to move toward
     * @throws GameActionException If movement fails
     */
    protected void moveToObjective(RobotController rc, MapLocation target) throws GameActionException {
        // Delegate to the proven soldier movement implementation
        // This preserves the original behavior while allowing subclasses to override
        // for unit-specific optimizations (e.g., Bug Two, Unrolled BFS)
        SoldierMovement.moveToObjective(rc, target, directions);
    }
    
    /**
     * Attacks the nearest enemy robot if present, otherwise explores.
     * 
     * This method delegates to the proven soldier combat implementation.
     * Subclasses can override this method to provide unit-specific combat mechanics
     * (e.g., Mopper mop swing, Splasher area attacks).
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If action fails
     */
    protected void attackNearestEnemy(RobotController rc) throws GameActionException {
        // Delegate to the proven soldier combat implementation
        // This preserves the original behavior (including Math.random() usage)
        // while allowing subclasses to override for unit-specific combat mechanics
        SoldierCombat.attackNearestEnemy(rc, directions);
    }
}

