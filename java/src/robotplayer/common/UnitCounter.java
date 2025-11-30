package robotplayer.common;

import battlecode.common.*;

/**
 * Utility class for counting nearby units.
 * Provides static methods to count different unit types within sensor range.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class UnitCounter {
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private UnitCounter() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
    
    /**
     * Count nearby allied units of a specific type within sensor range.
     * @param rc The RobotController instance
     * @param unitType The UnitType to count
     * @return Count of nearby units of the specified type
     */
    private static int countNearbyUnitType(RobotController rc, UnitType unitType) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (robot.type == unitType) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Count nearby allied Splashers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Splashers
     */
    public static int countNearbySplashers(RobotController rc) throws GameActionException {
        return countNearbyUnitType(rc, UnitType.SPLASHER);
    }
    
    /**
     * Count nearby allied Moppers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Moppers
     */
    public static int countNearbyMoppers(RobotController rc) throws GameActionException {
        return countNearbyUnitType(rc, UnitType.MOPPER);
    }
    
    /**
     * Count nearby allied Soldiers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Soldiers
     */
    public static int countNearbySoldiers(RobotController rc) throws GameActionException {
        return countNearbyUnitType(rc, UnitType.SOLDIER);
    }
    
    /**
     * Count nearby allied towers by checking if each robot's type is a tower.
     * Uses TowerUtils.isTowerType() to reduce cyclomatic complexity.
     * @param rc The RobotController instance
     * @return Count of nearby allied towers
     */
    public static int countNearbyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (TowerUtils.isTowerType(robot.type)) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Count nearby Money towers (all levels).
     * Uses TowerUtils.isMoneyTower() to reduce cyclomatic complexity.
     * @param rc The RobotController instance
     * @return Count of nearby Money towers
     */
    public static int countNearbyMoneyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (TowerUtils.isMoneyTower(robot.type)) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Count nearby Paint towers (all levels).
     * Uses TowerUtils.isPaintTower() to reduce cyclomatic complexity.
     * @param rc The RobotController instance
     * @return Count of nearby Paint towers
     */
    public static int countNearbyPaintTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (TowerUtils.isPaintTower(robot.type)) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Count nearby Defense towers (all levels).
     * Uses TowerUtils.isDefenseTower() to reduce cyclomatic complexity.
     * @param rc The RobotController instance
     * @return Count of nearby Defense towers
     */
    public static int countNearbyDefenseTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (TowerUtils.isDefenseTower(robot.type)) {
                    count++;
                }
            }
        }
        return count;
    }
}

