package robotplayer.tower;

import battlecode.common.*;
import robotplayer.common.TowerUtils;

/**
 * Builds indicator strings for defense towers.
 * Simplified to keep cyclomatic complexity low (CC < 11 target).
 */
public class DefenseTowerIndicatorBuilder {
    
    /**
     * Builds the complete indicator string for a defense tower.
     * @param rc The RobotController instance
     * @param enemyCount Number of enemies in range
     * @param singleHit Whether a single-block attack was performed
     * @param aoeHit Whether an AoE attack was performed
     * @return The complete indicator string
     */
    public String buildIndicator(RobotController rc, int enemyCount, 
                                boolean singleHit, boolean aoeHit) {
        StringBuilder indicator = new StringBuilder(buildLevelPrefix(rc));
        indicator.append(" | Enemies: ").append(enemyCount);
        
        String attackStatus = buildAttackStatus(singleHit, aoeHit, enemyCount);
        if (!attackStatus.isEmpty()) {
            indicator.append(attackStatus);
        }
        
        String cooldownStatus = buildCooldownStatus(rc);
        if (!cooldownStatus.isEmpty()) {
            indicator.append(cooldownStatus);
        }
        
        return indicator.toString();
    }
    
    /**
     * Builds the level prefix for the indicator (e.g., "Defense Tower L1").
     * @param rc The RobotController instance
     * @return The level prefix string
     */
    private String buildLevelPrefix(RobotController rc) {
        int level = TowerUtils.getTowerLevel(rc.getType());
        return "Defense Tower L" + level;
    }
    
    /**
     * Builds the attack status portion of the indicator string.
     * @param singleHit Whether a single-block attack was performed
     * @param aoeHit Whether an AoE attack was performed
     * @param enemyCount Number of enemies in range
     * @return The attack status string (empty if no status to show)
     */
    private String buildAttackStatus(boolean singleHit, boolean aoeHit, int enemyCount) {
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
    private String buildCooldownStatus(RobotController rc) {
        int cooldown = rc.getActionCooldownTurns();
        if (cooldown > 0) {
            return " | CD: " + cooldown;
        }
        return "";
    }
}

