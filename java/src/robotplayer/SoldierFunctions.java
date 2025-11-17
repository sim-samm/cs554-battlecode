package robotplayer;

// Battlecode stuff
import battlecode.common.*;
import robotplayer.soldier.*;

import java.util.Set;

/**
 * Facade class for backward compatibility.
 * 
 * This class delegates all method calls to specialized classes in the robotplayer.soldier package.
 * 
 * @deprecated This class is maintained for backward compatibility. New code should call the specialized classes
 * in robotplayer.soldier package directly. This facade will be removed in a future refactoring.
 */
@Deprecated
public class SoldierFunctions {

    /**
     * Moves the soldier toward a target location using smart pathfinding.
     * 
     * @param rc The RobotController instance
     * @param target The target location
     * @param directions Array of all possible directions
     */
    public static void moveToObjective(RobotController rc, MapLocation target, Direction[] directions) throws GameActionException {
        SoldierMovement.moveToObjective(rc, target, directions);
    }

    /**
     * Finds the closest visible, unoccupied ruin to the robot's current location.
     * 
     * @param rc The RobotController instance
     * @param knownTowerLocations The set of known allied tower locations
     * @return MapLocation of the closest visible unoccupied ruin, or null if no unoccupied ruins are visible
     */
    public static MapLocation findClosestRuin(RobotController rc, Set<MapLocation> knownTowerLocations) throws GameActionException {
        return SoldierRuinFinder.findClosestRuin(rc, knownTowerLocations);
    }

    /**
     * Attacks the nearest enemy robot if present, otherwise explores.
     * 
     * @param rc The RobotController instance
     * @param directions Array of all possible directions for movement
     */
    public static void attackNearestEnemy(RobotController rc, Direction[] directions) throws GameActionException {
        SoldierCombat.attackNearestEnemy(rc, directions);
    }

    /**
     * Scans nearby allied robots and updates the soldier's memory of known allied tower locations.
     * 
     * @param rc The RobotController instance
     * @param knownTowerLocations The set to update with known allied tower locations
     */
    public static void updateKnownAlliedTowers(RobotController rc, Set<MapLocation> knownTowerLocations) throws GameActionException {
        SoldierTowerMemory.updateKnownAlliedTowers(rc, knownTowerLocations);
    }

    /**
     * Checks if a given location is occupied by an allied tower.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The location to check for an allied tower
     * @return true if targetLoc contains an allied tower, false otherwise
     */
    public static boolean isOccupiedByAlliedTower(RobotController rc, MapLocation targetLoc) throws GameActionException {
        return SoldierTowerMemory.isOccupiedByAlliedTower(rc, targetLoc);
    }

    /**
     * Broadcasts a "Save Chips" signal to nearby towers when chips are below threshold.
     * 
     * @param rc The RobotController instance
     */
    public static void broadcastSaveChipsSignal(RobotController rc) throws GameActionException {
        SoldierMessaging.broadcastSaveChipsSignal(rc);
    }

    /**
     * Sends a "Tower Built" signal to all nearby towers when a tower has been successfully completed.
     * 
     * @param rc The RobotController instance
     */
    public static void broadcastTowerBuiltSignal(RobotController rc) throws GameActionException {
        SoldierMessaging.broadcastTowerBuiltSignal(rc);
    }

    /**
     * Finds the nearest allied tower to the soldier's current location.
     * 
     * @param rc The RobotController instance
     * @return RobotInfo of the closest tower, or null if no towers are nearby
     */
    public static RobotInfo findNearestTower(RobotController rc) throws GameActionException {
        return SoldierTowerMemory.findNearestTower(rc);
    }

    /**
     * Determines the next tower type to build based on strategic priority.
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built
     * @return UnitType representing the priority tower to build
     */
    public static UnitType getTowerBuildingPriority(RobotController rc, MapLocation ruinLoc) throws GameActionException {
        return SoldierTowerPriority.getTowerBuildingPriority(rc, ruinLoc);
    }

    /**
     * Monitors chip count after painting is complete and completes tower when ready.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     */
    public static void monitorChipsAndCompleteTower(RobotController rc, MapLocation targetLoc) throws GameActionException {
        SoldierTowerBuilder.monitorChipsAndCompleteTower(rc, targetLoc);
    }

    /**
     * Checks if all pattern tiles have paint matching their marks.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     * @return true if all marked tiles have matching paint, false otherwise
     */
    public static boolean isPaintingComplete(RobotController rc, MapLocation targetLoc) throws GameActionException {
        return SoldierTowerBuilder.isPaintingComplete(rc, targetLoc);
    }

    /**
     * Counts nearby towers of a specific type within sensor range.
     * 
     * @param rc The RobotController instance
     * @param type The UnitType to count
     * @return Count of nearby towers of the specified type
     */
    public static int countTowerType(RobotController rc, UnitType type) throws GameActionException {
        return SoldierTowerUtils.countTowerType(rc, type);
    }

    /**
     * Checks if a UnitType is any level of Money tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Money tower, false otherwise
     */
    public static boolean isMoneyTower(UnitType towerType) {
        return SoldierTowerUtils.isMoneyTower(towerType);
    }

    /**
     * Checks if a UnitType is any level of Paint tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Paint tower, false otherwise
     */
    public static boolean isPaintTower(UnitType towerType) {
        return SoldierTowerUtils.isPaintTower(towerType);
    }

    /**
     * Checks if a UnitType is any level of Defense tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Defense tower, false otherwise
     */
    public static boolean isDefenseTower(UnitType towerType) {
        return SoldierTowerUtils.isDefenseTower(towerType);
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a facade class and should not be instantiated.
     */
    private SoldierFunctions() {
        throw new AssertionError("Facade class cannot be instantiated");
    }
}
