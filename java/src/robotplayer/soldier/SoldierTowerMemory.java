package robotplayer.soldier;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
import java.util.Set;

/**
 * Manages tower detection and memory for soldiers.
 * Tracks known allied tower locations and checks if locations are occupied by towers.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierTowerMemory {

    /**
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
            if (TowerUtils.isTowerType(ally.type)) {
                knownTowerLocations.add(ally.location);
            }
        }
    }

    /**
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
        return TowerUtils.isTowerType(robotAtLocation.type);
    }

    /**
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
            if (TowerUtils.isTowerType(robot.type)) {
                int distanceSquared = myLoc.distanceSquaredTo(robot.location);
                if (distanceSquared < minDistanceSquared) {
                    minDistanceSquared = distanceSquared;
                    nearestTower = robot;
                }
            }
        }
        
        return nearestTower;
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierTowerMemory() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

