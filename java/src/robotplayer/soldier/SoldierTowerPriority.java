package robotplayer.soldier;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Handles tower building priority logic for soldiers.
 * Determines which tower type to build based on strategic priorities:
 * - Enemy threat detection
 * - Early game economic growth
 * - Defense tower percentage requirements
 * - Resource balance
 * - Default alternation
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierTowerPriority {
    
    /**
     * Inner class to hold tower counts for priority calculation.
     */
    static final class TowerCounts {
        final int moneyTowers;
        final int paintTowers;
        final int defenseTowers;
        final int totalTowers;
        
        TowerCounts(int moneyTowers, int paintTowers, int defenseTowers) {
            this.moneyTowers = moneyTowers;
            this.paintTowers = paintTowers;
            this.defenseTowers = defenseTowers;
            this.totalTowers = moneyTowers + paintTowers + defenseTowers;
        }
    }

    /**
     * Determines the next tower type to build based on sophisticated strategic priority:
     * Priority 0 (Highest): Defense Tower when enemies are nearby (>= 2 enemies within radius squared 20)
     * Priority 1: Early game logic (totalTowers < 4) - check for enemies first, then prioritize Money/Paint for rapid economic growth
     * Priority 2: Defense Tower percentage check - ensure at least 20% are Defense Towers using ceiling function
     * Priority 3: Resource balance with ratios (1.5x threshold) - address critical resource imbalances
     * Priority 4: Default alternation - alternate Money/Paint when resources are balanced
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built (used for enemy proximity check)
     * @return UnitType representing the priority tower to build
     */
    public static UnitType getTowerBuildingPriority(RobotController rc, MapLocation ruinLoc) throws GameActionException {
        // Priority 0 (Highest): Check for enemy proximity - Defense Tower priority
        UnitType enemyThreatResult = checkEnemyThreat(rc, ruinLoc);
        if (enemyThreatResult != null) {
            return enemyThreatResult;
        }
        
        // Get tower counts (inject global counts as parameters)
        int globalMoneyTowers = RobotPlayer.getGlobalMoneyTowerCount();
        int globalPaintTowers = RobotPlayer.getGlobalPaintTowerCount();
        int globalDefenseTowers = RobotPlayer.getGlobalDefenseTowerCount();
        TowerCounts counts = getTowerCounts(rc, globalMoneyTowers, globalPaintTowers, globalDefenseTowers);
        int enemiesNearRuin = countEnemiesNearRuin(rc, ruinLoc, SoldierConstants.ENEMY_DETECTION_RADIUS_SQUARED);
        
        // Priority 1: Early game logic
        UnitType earlyGameResult = checkEarlyGameLogic(counts.totalTowers, enemiesNearRuin, counts.moneyTowers, counts.paintTowers);
        if (earlyGameResult != null) {
            return earlyGameResult;
        }
        
        // Priority 2: Defense Tower percentage check
        UnitType defensePercentageResult = checkDefensePercentage(counts.totalTowers, counts.defenseTowers);
        if (defensePercentageResult != null) {
            return defensePercentageResult;
        }
        
        // Priority 3: Resource balance with ratios
        UnitType resourceBalanceResult = checkResourceBalance(counts.moneyTowers, counts.paintTowers);
        if (resourceBalanceResult != null) {
            return resourceBalanceResult;
        }
        
        // Priority 4: Default alternation
        return getDefaultTowerType(counts.moneyTowers, counts.paintTowers);
    }

    /**
     * Helper function: checkEnemyThreat
     * Checks if there are enough enemies near the ruin to prioritize Defense Tower.
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built
     * @return LEVEL_ONE_DEFENSE_TOWER if >= 2 enemies, null otherwise
     */
    private static UnitType checkEnemyThreat(RobotController rc, MapLocation ruinLoc) throws GameActionException {
        int enemiesNearRuin = countEnemiesNearRuin(rc, ruinLoc, SoldierConstants.ENEMY_DETECTION_RADIUS_SQUARED);
        if (enemiesNearRuin >= 2) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        return null;
    }

    /**
     * Helper function: getTowerCounts
     * Gets tower counts from local and global sources, returning the maximum of each.
     * 
     * @param rc The RobotController instance
     * @param globalMoneyTowers Global money tower count (injected parameter)
     * @param globalPaintTowers Global paint tower count (injected parameter)
     * @param globalDefenseTowers Global defense tower count (injected parameter)
     * @return TowerCounts object with all tower counts
     */
    private static TowerCounts getTowerCounts(RobotController rc, int globalMoneyTowers, int globalPaintTowers, int globalDefenseTowers) throws GameActionException {
        // Count local towers - need to use SoldierTowerUtils, but for now we'll call countTowerType
        // This will be updated when SoldierTowerUtils is created
        int localMoneyTowers = countTowerTypeLocal(rc, UnitType.LEVEL_ONE_MONEY_TOWER) +
                              countTowerTypeLocal(rc, UnitType.LEVEL_TWO_MONEY_TOWER) +
                              countTowerTypeLocal(rc, UnitType.LEVEL_THREE_MONEY_TOWER);
        int localPaintTowers = countTowerTypeLocal(rc, UnitType.LEVEL_ONE_PAINT_TOWER) +
                              countTowerTypeLocal(rc, UnitType.LEVEL_TWO_PAINT_TOWER) +
                              countTowerTypeLocal(rc, UnitType.LEVEL_THREE_PAINT_TOWER);
        int localDefenseTowers = countTowerTypeLocal(rc, UnitType.LEVEL_ONE_DEFENSE_TOWER) +
                                countTowerTypeLocal(rc, UnitType.LEVEL_TWO_DEFENSE_TOWER) +
                                countTowerTypeLocal(rc, UnitType.LEVEL_THREE_DEFENSE_TOWER);
        
        // Use maximum of global and local counts
        int moneyTowers = Math.max(localMoneyTowers, globalMoneyTowers >= 0 ? globalMoneyTowers : 0);
        int paintTowers = Math.max(localPaintTowers, globalPaintTowers >= 0 ? globalPaintTowers : 0);
        int defenseTowers = Math.max(localDefenseTowers, globalDefenseTowers >= 0 ? globalDefenseTowers : 0);
        
        return new TowerCounts(moneyTowers, paintTowers, defenseTowers);
    }

    /**
     * Helper function to count a specific tower type locally.
     * Uses SoldierTowerUtils for counting.
     */
    private static int countTowerTypeLocal(RobotController rc, UnitType type) throws GameActionException {
        return SoldierTowerUtils.countTowerType(rc, type);
    }

    /**
     * Helper function: checkEarlyGameLogic
     * Determines tower type for early game (totalTowers < 4).
     * 
     * @param totalTowers Total number of towers
     * @param enemiesNearRuin Number of enemies near the ruin
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build, or null if not in early game
     */
    private static UnitType checkEarlyGameLogic(int totalTowers, int enemiesNearRuin, int moneyTowers, int paintTowers) {
        if (totalTowers >= SoldierConstants.EARLY_GAME_LIMIT) {
            return null; // Not in early game
        }
        
        // Check for any enemies near the ruin - if present, prioritize defense even in early game
        if (enemiesNearRuin >= 1) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        
        // No immediate threat - proceed with economic growth logic
        if (moneyTowers < paintTowers) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        } else if (paintTowers < moneyTowers) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        } else {
            // Tie: Favor Paint Tower when counts are equal to prevent Money bias
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
    }

    /**
     * Helper function: checkDefensePercentage
     * Checks if Defense Tower percentage requirement is met.
     * 
     * @param totalTowers Total number of towers
     * @param defenseTowers Number of defense towers
     * @return LEVEL_ONE_DEFENSE_TOWER if below threshold, null otherwise
     */
    private static UnitType checkDefensePercentage(int totalTowers, int defenseTowers) {
        int requiredDefense = (totalTowers + 4) / SoldierConstants.DEFENSE_TOWER_PERCENTAGE_DENOMINATOR; // Ceiling function
        if (defenseTowers < requiredDefense) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        }
        return null;
    }

    /**
     * Helper function: checkResourceBalance
     * Checks if resource balance requires building a specific tower type.
     * 
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build if imbalance detected, null otherwise
     */
    private static UnitType checkResourceBalance(int moneyTowers, int paintTowers) {
        // If paint towers are critically low (paintTowers * 3 < moneyTowers * 2)
        if (paintTowers * 3 < moneyTowers * 2) {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
        
        // If money towers are critically low (moneyTowers * 3 < paintTowers * 2)
        if (moneyTowers * 3 < paintTowers * 2) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        }
        
        return null; // Resources are balanced
    }

    /**
     * Helper function: getDefaultTowerType
     * Returns the default tower type when all other priorities are satisfied.
     * 
     * @param moneyTowers Number of money towers
     * @param paintTowers Number of paint towers
     * @return UnitType to build
     */
    private static UnitType getDefaultTowerType(int moneyTowers, int paintTowers) {
        if (moneyTowers == paintTowers) {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Favor Paint when equal
        } else if (moneyTowers < paintTowers) {
            return UnitType.LEVEL_ONE_MONEY_TOWER; // Money is behind
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Paint is behind
        }
    }

    /**
     * Helper function: countEnemiesNearRuin
     * Counts enemy units within a specified radius squared of a ruin location.
     * Used to determine if Defense Tower priority should be triggered (>= 2 enemies).
     * 
     * @param rc The RobotController instance
     * @param ruinLoc The ruin location where the tower will be built
     * @param radiusSquared The detection radius squared (distance threshold)
     * @return Count of enemy units within radiusSquared distance of ruinLoc
     */
    private static int countEnemiesNearRuin(RobotController rc, MapLocation ruinLoc, int radiusSquared) throws GameActionException {
        // Sense all nearby enemy robots within the maximum sensor range
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        
        // Handle null case (e.g., in tests where senseNearbyRobots is not mocked)
        if (nearbyEnemies == null) {
            return 0;
        }
        
        int enemyCount = 0;
        for (RobotInfo enemy : nearbyEnemies) {
            // Check if enemy is within radiusSquared distance of the ruin location
            int distanceSquared = ruinLoc.distanceSquaredTo(enemy.location);
            if (distanceSquared <= radiusSquared) {
                enemyCount++;
            }
        }
        
        return enemyCount;
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierTowerPriority() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

