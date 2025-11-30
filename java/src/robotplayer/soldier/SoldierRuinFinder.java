package robotplayer.soldier;

import battlecode.common.*;
import java.util.Set;

/**
 * Handles ruin discovery and validation for soldiers.
 * Finds the closest unoccupied ruins and checks if ruins are available for tower building.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierRuinFinder {

    /**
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
        if (!robotplayer.soldier.SoldierTowerMemory.isOccupiedByAlliedTower(rc, ruinLoc)) {
            return true; // Ruin is not occupied
        } else {
            // Add to memory so we don't check it again
            knownTowerLocations.add(ruinLoc);
            return false;
        }
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierRuinFinder() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

