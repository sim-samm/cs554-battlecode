package robotplayer.tower;

import battlecode.common.*;
import robotplayer.common.GameConstants;

/**
 * Manages defense tower attack logic with minimal delegation for bytecode efficiency.
 * Consolidates single-block and AoE attack execution.
 */
public class DefenseTowerAttackManager {
    
    private final DefenseTowerTargetSelector targetSelector;
    private final DefenseTowerAoECalculator aoECalculator;
    
    /**
     * Constructor initializes component dependencies.
     */
    public DefenseTowerAttackManager() {
        this.targetSelector = new DefenseTowerTargetSelector();
        this.aoECalculator = new DefenseTowerAoECalculator();
    }
    
    /**
     * Executes a single-block attack on the highest priority target.
     * @param rc The RobotController instance
     * @param enemies Array of nearby enemies
     * @return true if an attack was successfully executed and hit a target
     */
    public boolean executeSingleBlockAttack(RobotController rc, RobotInfo[] enemies) 
            throws GameActionException {
        if (!rc.isActionReady()) {
            return false;
        }
        
        MapLocation towerLoc = rc.getLocation();
        int attackRangeSquared = getAttackRangeSquared(rc);
        RobotInfo bestTarget = targetSelector.selectBestTarget(rc, enemies, towerLoc, attackRangeSquared);
        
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
     * Executes an AoE attack that damages all enemies within range.
     * @param rc The RobotController instance
     * @param enemies Array of nearby enemies
     * @return true if an attack was successfully executed and hit at least one target
     */
    public boolean executeAoEAttack(RobotController rc, RobotInfo[] enemies) 
            throws GameActionException {
        if (!rc.isActionReady()) {
            return false;
        }
        
        if (enemies.length == 0) {
            return false;
        }
        
        MapLocation towerLoc = rc.getLocation();
        int attackRangeSquared = getAttackRangeSquared(rc);
        MapLocation bestAoECenter = aoECalculator.findOptimalCenter(towerLoc, enemies, attackRangeSquared);
        
        if (bestAoECenter != null && rc.canAttack(bestAoECenter)) {
            rc.attack(bestAoECenter);
            System.out.println("Defense Tower AoE attack centered at " + bestAoECenter);
            return true;
        }
        
        return false;
    }
    
    /**
     * Gets the attack range squared for the tower.
     * Uses GameConstants as the source of truth.
     * 
     * Note: If UnitType provides actionRadiusSquared in future Battlecode versions,
     * this method should be updated to access it dynamically.
     * 
     * @param rc The RobotController instance (currently unused, kept for future UnitType access)
     * @return The attack range squared
     */
    public int getAttackRangeSquared(RobotController rc) {
        return GameConstants.DEFENSE_TOWER_ATTACK_RANGE_SQUARED;
    }
}

