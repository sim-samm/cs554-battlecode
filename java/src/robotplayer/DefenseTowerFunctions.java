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
 */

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
            // Only target robots, not towers
            if (enemy.type == UnitType.LEVEL_ONE_MONEY_TOWER || 
                enemy.type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                enemy.type == UnitType.LEVEL_ONE_DEFENSE_TOWER) {
                continue;
            }
            
            int distance = towerLoc.distanceSquaredTo(enemy.location);
            if (distance > ATTACK_RANGE_SQUARED) {
                continue;
            }
            
            // Score based on health (lower is better) and distance (closer is better)
            // Prioritize low health enemies
            int score = enemy.health * 100 + distance;
            
            if (score < bestScore) {
                bestScore = score;
                bestTarget = enemy;
            }
        }
        
        return bestTarget;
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
        
        // Strategy: Find the center of mass of all enemies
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
        
        // Calculate centroid
        int centerX = sumX / count;
        int centerY = sumY / count;
        MapLocation centroid = new MapLocation(centerX, centerY);
        
        // If centroid is out of range, use the closest enemy location instead
        if (towerLoc.distanceSquaredTo(centroid) > ATTACK_RANGE_SQUARED) {
            MapLocation closest = enemies[0].location;
            int closestDist = towerLoc.distanceSquaredTo(closest);
            
            for (RobotInfo enemy : enemies) {
                int dist = towerLoc.distanceSquaredTo(enemy.location);
                if (dist < closestDist && dist <= ATTACK_RANGE_SQUARED) {
                    closestDist = dist;
                    closest = enemy.location;
                }
            }
            return closest;
        }
        
        return centroid;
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
        
        if (singleHit || aoeHit) {
            indicator.append(" | Attacks: ");
            if (singleHit) indicator.append("Single ");
            if (aoeHit) indicator.append("AoE ");
        } else if (enemyCount > 0) {
            indicator.append(" | Cooling down");
        }
        
        if (rc.getActionCooldownTurns() > 0) {
            indicator.append(" | CD: ").append(rc.getActionCooldownTurns());
        }
        
        rc.setIndicatorString(indicator.toString());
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
