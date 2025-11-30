package robotplayer;

import battlecode.common.*;

/**
 * Defense Tower Functions for Battlecode 2025
 * 
 * Defense towers have two attack modes per turn:
 * 1. Single-block attack: High damage to one target
 * 2. AoE attack: Lower damage to all enemies in range
 * 
 * They also provide passive buffs to all allied towers and generate chips when attacking.
 * 
 * @deprecated This class has been replaced by {@link DefenseTowerHandler} which extends
 * {@link BaseTowerHandler} and follows the established handler pattern used by
 * PaintTowerHandler and MoneyTowerHandler. Defense towers are now integrated into
 * {@link UnitHandlerFactory} and should be accessed through the handler system.
 * 
 * Migration: Defense towers are automatically handled via DefenseTowerHandler when
 * created through UnitHandlerFactory. No code changes are required for existing
 * tower instances.
 * 
 * This class is kept for backward compatibility and will be removed in a future release.
 */
@Deprecated
public class DefenseTowerFunctions {
    
    // Constants from spec
    private static final int ATTACK_RANGE = 4;
    private static final int ATTACK_RANGE_SQUARED = 16; // 4^2 for distance calculations
    
    // Damage values by level [Level1, Level2, Level3]
    private static final int[] SINGLE_BLOCK_DAMAGE = {40, 50, 60};
    private static final int[] AOE_DAMAGE = {20, 25, 35};
    private static final int[] CHIPS_PER_ATTACK = {20, 30, 40};
    
    /**
     * Main execution method for defense tower turns.
     * Coordinates all defense tower actions in priority order.
     */
    public static void runDefenseTower(RobotController rc) throws GameActionException {
        // 1. Gather intelligence about nearby enemies
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(ATTACK_RANGE, rc.getTeam().opponent());
        
        if (nearbyEnemies.length == 0) {
            rc.setIndicatorString("Defense Tower: No enemies in range");
            return;
        }
        
        // 2. Perform single-block attack (high priority target)
        boolean singleBlockHit = performSingleBlockAttack(rc, nearbyEnemies);
        
        // 3. Perform AoE attack (hits all enemies in range)
        boolean aoeHit = performAoEAttack(rc, nearbyEnemies);
        
        // 4. Update status indicator
        updateIndicator(rc, nearbyEnemies.length, singleBlockHit, aoeHit);
    }
    
    /**
     * Performs a single-block attack on the highest priority target.
     * Priority: Closest enemy with lowest health.
     * 
     * @return true if an attack was successfully executed and hit a target
     */
    private static boolean performSingleBlockAttack(RobotController rc, RobotInfo[] enemies) 
            throws GameActionException {
        if (!rc.isActionReady()) {
            return false;
        }
        
        RobotInfo bestTarget = selectBestSingleTarget(rc, enemies);
        if (bestTarget == null) {
            return false;
        }
        
        if (rc.canAttack(bestTarget.location)) {
            rc.attack(bestTarget.location);
            System.out.println("Defense Tower single-block attack on " + bestTarget.location);
            return true;
        }
        
        return false;
    }
    
    /**
     * Performs an AoE attack that damages all enemies within range.
     * 
     * @return true if an attack was successfully executed and hit at least one target
     */
    private static boolean performAoEAttack(RobotController rc, RobotInfo[] enemies) 
            throws GameActionException {
        if (!rc.isActionReady()) {
            return false;
        }
        
        if (enemies.length == 0) {
            return false;
        }
        
        // Find the center point that maximizes enemy coverage
        MapLocation bestAoECenter = findBestAoECenter(rc, enemies);
        
        if (bestAoECenter != null && rc.canAttack(bestAoECenter)) {
            rc.attack(bestAoECenter);
            System.out.println("Defense Tower AoE attack centered at " + bestAoECenter);
            return true;
        }
        
        return false;
    }
    
    /**
     * Selects the best target for single-block attack.
     * Priority: Lowest health enemies that are closest.
     */
    private static RobotInfo selectBestSingleTarget(RobotController rc, RobotInfo[] enemies) {
        if (enemies.length == 0) {
            return null;
        }
        
        RobotInfo bestTarget = null;
        int bestScore = Integer.MAX_VALUE;
        MapLocation towerLoc = rc.getLocation();
        
        for (RobotInfo enemy : enemies) {
            if (!isValidTarget(enemy)) {
                continue;
            }
            
            int distance = towerLoc.distanceSquaredTo(enemy.location);
            if (distance > ATTACK_RANGE_SQUARED) {
                continue;
            }
            
            int score = calculateTargetScore(enemy, towerLoc, distance);
            if (score < bestScore) {
                bestScore = score;
                bestTarget = enemy;
            }
        }
        
        return bestTarget;
    }
    
    /**
     * Checks if an enemy is a valid target (not a tower).
     * @param enemy The enemy robot info
     * @return true if the enemy is a valid target, false otherwise
     */
    private static boolean isValidTarget(RobotInfo enemy) {
        // Only target robots, not towers
        return enemy.type != UnitType.LEVEL_ONE_MONEY_TOWER && 
               enemy.type != UnitType.LEVEL_ONE_PAINT_TOWER &&
               enemy.type != UnitType.LEVEL_ONE_DEFENSE_TOWER;
    }
    
    /**
     * Calculates the target score for prioritization.
     * Lower score = higher priority.
     * Score based on health (lower is better) and distance (closer is better).
     * @param enemy The enemy robot info
     * @param towerLoc The tower's location
     * @param distance The squared distance to the enemy
     * @return The target score (lower is better)
     */
    private static int calculateTargetScore(RobotInfo enemy, MapLocation towerLoc, int distance) {
        // Prioritize low health enemies
        return enemy.health * 100 + distance;
    }
    
    /**
     * Finds the optimal center point for AoE attack to maximize enemy hits.
     * Uses a simple heuristic: the centroid of enemy positions.
     */
    private static MapLocation findBestAoECenter(RobotController rc, RobotInfo[] enemies) {
        if (enemies.length == 0) {
            return null;
        }
        
        MapLocation towerLoc = rc.getLocation();
        MapLocation centroid = calculateCentroid(towerLoc, enemies);
        
        if (centroid == null) {
            return null;
        }
        
        // If centroid is out of range, use the closest enemy location instead
        if (towerLoc.distanceSquaredTo(centroid) > ATTACK_RANGE_SQUARED) {
            return findClosestEnemyInRange(towerLoc, enemies);
        }
        
        return centroid;
    }
    
    /**
     * Calculates the centroid (center of mass) of enemies in range.
     * @param towerLoc The tower's location
     * @param enemies Array of enemy robots
     * @return The centroid location, or null if no enemies in range
     */
    private static MapLocation calculateCentroid(MapLocation towerLoc, RobotInfo[] enemies) {
        int sumX = 0;
        int sumY = 0;
        int count = 0;
        
        for (RobotInfo enemy : enemies) {
            if (towerLoc.distanceSquaredTo(enemy.location) <= ATTACK_RANGE_SQUARED) {
                sumX += enemy.location.x;
                sumY += enemy.location.y;
                count++;
            }
        }
        
        if (count == 0) {
            return null;
        }
        
        int centerX = sumX / count;
        int centerY = sumY / count;
        return new MapLocation(centerX, centerY);
    }
    
    /**
     * Finds the closest enemy location within attack range.
     * @param towerLoc The tower's location
     * @param enemies Array of enemy robots
     * @return The closest enemy location in range, or null if none found
     */
    private static MapLocation findClosestEnemyInRange(MapLocation towerLoc, RobotInfo[] enemies) {
        if (enemies.length == 0) {
            return null;
        }
        
        MapLocation closest = null;
        int closestDist = Integer.MAX_VALUE;
        
        for (RobotInfo enemy : enemies) {
            int dist = towerLoc.distanceSquaredTo(enemy.location);
            if (dist < closestDist && dist <= ATTACK_RANGE_SQUARED) {
                closestDist = dist;
                closest = enemy.location;
            }
        }
        
        return closest;
    }
    
    /**
     * Counts how many enemies would be hit by an AoE attack at a given location.
     */
    private static int countEnemiesInAoE(RobotController rc, MapLocation center, RobotInfo[] enemies) {
        int count = 0;
        for (RobotInfo enemy : enemies) {
            if (center.distanceSquaredTo(enemy.location) <= ATTACK_RANGE_SQUARED) {
                count++;
            }
        }
        return count;
    }
    
    /**
     * Gets the tower's current level (1, 2, or 3).
     */
    private static int getTowerLevel(RobotController rc) {
        UnitType type = rc.getType();
        if (type == UnitType.LEVEL_THREE_DEFENSE_TOWER) return 3;
        if (type == UnitType.LEVEL_TWO_DEFENSE_TOWER) return 2;
        return 1;
    }
    
    /**
     * Updates the tower's indicator string with current status.
     */
    private static void updateIndicator(RobotController rc, int enemyCount, 
                                       boolean singleHit, boolean aoeHit) {
        int level = getTowerLevel(rc);
        StringBuilder indicator = new StringBuilder("Defense Tower L");
        indicator.append(level);
        indicator.append(" | Enemies: ").append(enemyCount);
        
        String attackStatus = buildAttackStatus(singleHit, aoeHit, enemyCount);
        if (!attackStatus.isEmpty()) {
            indicator.append(attackStatus);
        }
        
        String cooldownInfo = buildCooldownInfo(rc);
        if (!cooldownInfo.isEmpty()) {
            indicator.append(cooldownInfo);
        }
        
        rc.setIndicatorString(indicator.toString());
    }
    
    /**
     * Builds the attack status portion of the indicator string.
     * @param singleHit Whether a single-block attack was performed
     * @param aoeHit Whether an AoE attack was performed
     * @param enemyCount Number of enemies in range
     * @return The attack status string (empty if no status to show)
     */
    private static String buildAttackStatus(boolean singleHit, boolean aoeHit, int enemyCount) {
        if (singleHit || aoeHit) {
            StringBuilder status = new StringBuilder(" | Attacks: ");
            if (singleHit) status.append("Single ");
            if (aoeHit) status.append("AoE ");
            return status.toString();
        } else if (enemyCount > 0) {
            return " | Cooling down";
        }
        return "";
    }
    
    /**
     * Builds the cooldown information portion of the indicator string.
     * @param rc The RobotController instance
     * @return The cooldown info string (empty if no cooldown)
     */
    private static String buildCooldownInfo(RobotController rc) {
        int cooldown = rc.getActionCooldownTurns();
        if (cooldown > 0) {
            return " | CD: " + cooldown;
        }
        return "";
    }
    
    /**
     * Attempts to upgrade the tower to the next level if resources are available.
     * This would be called by a robot adjacent to the tower, not by the tower itself.
     */
    public static boolean attemptUpgrade(RobotController rc, MapLocation towerLocation) 
            throws GameActionException {
        if (!rc.canUpgradeTower(towerLocation)) {
            return false;
        }
        
        rc.upgradeTower(towerLocation);
        System.out.println("Upgraded defense tower at " + towerLocation);
        return true;
    }
}
