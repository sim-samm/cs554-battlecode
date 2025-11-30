package robotplayer.common;

import battlecode.common.*;
import java.util.Map;

/**
 * General utility functions for tower type identification and counting.
 * Provides helper methods to check tower types and count towers.
 * These utilities are used across all unit types.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class TowerUtils {

    /**
     * Static map mapping tower UnitTypes to their level (1, 2, or 3).
     * Provides O(1) lookup performance and minimal cyclomatic complexity.
     */
    private static final Map<UnitType, Integer> TOWER_LEVEL_MAP = Map.of(
        UnitType.LEVEL_ONE_PAINT_TOWER, 1,
        UnitType.LEVEL_ONE_MONEY_TOWER, 1,
        UnitType.LEVEL_ONE_DEFENSE_TOWER, 1,
        UnitType.LEVEL_TWO_PAINT_TOWER, 2,
        UnitType.LEVEL_TWO_MONEY_TOWER, 2,
        UnitType.LEVEL_TWO_DEFENSE_TOWER, 2,
        UnitType.LEVEL_THREE_PAINT_TOWER, 3,
        UnitType.LEVEL_THREE_MONEY_TOWER, 3,
        UnitType.LEVEL_THREE_DEFENSE_TOWER, 3
    );

    /**
     * Checks if a UnitType is any level of Paint, Money, or Defense tower.
     * 
     * @param type The UnitType to check
     * @return true if type is any tower type, false otherwise
     */
    public static boolean isTowerType(UnitType type) {
        return type == UnitType.LEVEL_ONE_PAINT_TOWER ||
               type == UnitType.LEVEL_TWO_PAINT_TOWER ||
               type == UnitType.LEVEL_THREE_PAINT_TOWER ||
               type == UnitType.LEVEL_ONE_MONEY_TOWER ||
               type == UnitType.LEVEL_TWO_MONEY_TOWER ||
               type == UnitType.LEVEL_THREE_MONEY_TOWER ||
               type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
               type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
               type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
    }

    /**
     * Checks if a UnitType is any level of Money tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Money tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isMoneyTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_MONEY_TOWER ||
               towerType == UnitType.LEVEL_TWO_MONEY_TOWER ||
               towerType == UnitType.LEVEL_THREE_MONEY_TOWER;
    }

    /**
     * Checks if a UnitType is any level of Paint tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Paint tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isPaintTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_PAINT_TOWER ||
               towerType == UnitType.LEVEL_TWO_PAINT_TOWER ||
               towerType == UnitType.LEVEL_THREE_PAINT_TOWER;
    }

    /**
     * Checks if a UnitType is any level of Defense tower.
     * 
     * @param towerType The UnitType to check
     * @return true if type is any Defense tower (LEVEL_ONE, LEVEL_TWO, or LEVEL_THREE), false otherwise
     */
    public static boolean isDefenseTower(UnitType towerType) {
        return towerType == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
               towerType == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
               towerType == UnitType.LEVEL_THREE_DEFENSE_TOWER;
    }

    /**
     * Determines the category (MONEY, PAINT, DEFENSE) of a tower type.
     * 
     * @param towerType The UnitType to categorize
     * @return Category string (MONEY, PAINT, DEFENSE, or UNKNOWN)
     */
    public static String getTowerCategory(UnitType towerType) {
        if (isMoneyTower(towerType)) {
            return GameConstants.TOWER_CATEGORY_MONEY;
        }
        if (isPaintTower(towerType)) {
            return GameConstants.TOWER_CATEGORY_PAINT;
        }
        if (isDefenseTower(towerType)) {
            return GameConstants.TOWER_CATEGORY_DEFENSE;
        }
        return GameConstants.TOWER_CATEGORY_UNKNOWN;
    }

    /**
     * Returns the level of a tower type (1, 2, or 3).
     * Works for Paint, Money, and Defense towers.
     * 
     * @param type The UnitType to check
     * @return The tower level (1, 2, or 3), or 0 if not a tower type
     */
    public static int getTowerLevel(UnitType type) {
        return TOWER_LEVEL_MAP.getOrDefault(type, 0);
    }

    /**
     * Counts nearby towers of a specific type within sensor range.
     * 
     * @param rc The RobotController instance
     * @param type The UnitType to count (e.g., LEVEL_ONE_PAINT_TOWER)
     * @return Count of nearby towers of the specified type
     */
    public static int countTowerType(RobotController rc, UnitType type) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyRobots == null) {
            return 0;
        }
        
        for (RobotInfo robot : nearbyRobots) {
            if (robot.type == type) {
                count++;
            }
        }
        
        return count;
    }

    /**
     * Counts the number of towers in a RobotInfo array.
     * 
     * @param robots Array of RobotInfo to count
     * @return Number of towers found
     */
    public static int countTowersInArray(RobotInfo[] robots) {
        if (robots == null) {
            return 0;
        }
        int count = 0;
        for (RobotInfo robot : robots) {
            if (isTowerType(robot.type)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private TowerUtils() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

