package robotplayer.tower;

import battlecode.common.*;

/**
 * Strategy pattern for defense tower target selection.
 * Handles target prioritization logic with low cyclomatic complexity.
 * 
 * Target priority: Lowest health enemies that are closest.
 */
public class DefenseTowerTargetSelector {
    
    /**
     * Selects the best target for single-block attack.
     * Priority: Lowest health enemies that are closest.
     * 
     * @param rc The RobotController instance
     * @param enemies Array of nearby enemies
     * @param towerLoc The tower's location
     * @param attackRangeSquared The attack range squared
     * @return The best target, or null if no valid target found
     */
    public RobotInfo selectBestTarget(RobotController rc, RobotInfo[] enemies, 
                                     MapLocation towerLoc, int attackRangeSquared) {
        if (enemies.length == 0) {
            return null;
        }
        
        RobotInfo bestTarget = null;
        int bestScore = Integer.MAX_VALUE;
        
        for (RobotInfo enemy : enemies) {
            if (!isValidTarget(enemy)) {
                continue;
            }
            
            int distance = towerLoc.distanceSquaredTo(enemy.location);
            if (distance > attackRangeSquared) {
                continue;
            }
            
            int score = calculateScore(enemy, distance);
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
    private boolean isValidTarget(RobotInfo enemy) {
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
     * @param distance The squared distance to the enemy
     * @return The target score (lower is better)
     */
    private int calculateScore(RobotInfo enemy, int distance) {
        // Prioritize low health enemies
        return enemy.health * 100 + distance;
    }
}

