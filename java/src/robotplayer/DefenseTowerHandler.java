package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
import robotplayer.common.TowerUpgradeConstants;
import robotplayer.common.GameConstants;
import robotplayer.tower.*;

/**
 * Handler for Defense Tower unit type.
 * Manages defense tower behavior including attacks, upgrades, and indicator updates.
 * 
 * This class extends BaseTowerHandler and implements the UnitHandler interface,
 * providing polymorphic behavior for Defense Tower units in the Battlecode game.
 */
public class DefenseTowerHandler extends BaseTowerHandler {
    
    private final DefenseTowerAttackManager attackManager;
    private final DefenseTowerIndicatorBuilder indicatorBuilder;
    
    // Each tower tracks its saving state as an instance variable.
    // This is tower-specific state that doesn't need team-wide synchronization.
    private int savingTurns = 0;
    
    /**
     * Constructor initializes component dependencies.
     */
    public DefenseTowerHandler() {
        super();
        this.attackManager = new DefenseTowerAttackManager();
        this.indicatorBuilder = new DefenseTowerIndicatorBuilder();
    }
    
    /**
     * Runs the defense-specific logic for a Defense Tower.
     * Handles attack logic, upgrade logic, and defense-specific indicator updates.
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If a game action fails
     */
    @Override
    protected void runTowerSpecificLogic(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        
        // Determine if we should respect the global saving state
        boolean respectSaving = shouldRespectSavingState(rc, level);
        
        // Update saving turns based on global state, but only if we should respect it
        if (RobotPlayer.savingChips && respectSaving) {
            // Only set saving window if we don't have enough chips for upgrade
            savingTurns = Math.max(savingTurns, 2);
        } else if (!respectSaving && savingTurns > 0) {
            // If we can afford upgrade autonomously, clear saving state
            savingTurns = 0;
        }

        // If saving is active and we should respect it, count down and only update indicator
        if (savingTurns > 0 && respectSaving) {
            savingTurns--;
            updateDefenseIndicator(rc, level, false, false);
            attemptUpgrade(rc); // Still attempt upgrade even when saving (autonomous override)
            return;
        }

        // Normal behavior: perform attacks, update indicator, and attempt upgrade
        boolean[] attackResults = performAttacks(rc);
        updateDefenseIndicator(rc, level, attackResults[0], attackResults[1]);
        attemptUpgrade(rc);
    }
    
    /**
     * Performs defense tower attacks (single-block and AoE).
     * @param rc The RobotController instance
     * @return Array with [singleHit, aoeHit] attack results
     * @throws GameActionException If a game action fails
     */
    private boolean[] performAttacks(RobotController rc) throws GameActionException {
        int attackRange = 4; // Defense tower attack range
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(attackRange, rc.getTeam().opponent());
        
        boolean[] results = {false, false};
        
        if (nearbyEnemies.length == 0) {
            return results;
        }
        
        // Perform single-block attack (high priority target)
        results[0] = attackManager.executeSingleBlockAttack(rc, nearbyEnemies);
        
        // Perform AoE attack (hits all enemies in range)
        results[1] = attackManager.executeAoEAttack(rc, nearbyEnemies);
        
        return results;
    }
    
    /**
     * Updates defense-specific indicator string with diagnostic information.
     * Shows tower level, enemy count, attack status, and upgrade readiness.
     * @param rc RobotController instance
     * @param level Tower level (1, 2, or 3)
     * @param singleHit Whether single-block attack was performed
     * @param aoeHit Whether AoE attack was performed
     */
    private void updateDefenseIndicator(RobotController rc, int level, 
                                       boolean singleHit, boolean aoeHit) throws GameActionException {
        int attackRange = 4;
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(attackRange, rc.getTeam().opponent());
        int enemyCount = nearbyEnemies.length;
        
        String indicator = indicatorBuilder.buildIndicator(rc, enemyCount, singleHit, aoeHit);
        
        // Append upgrade status similar to Paint/Money towers
        int currentChips = rc.getChips();
        int requiredChips = getRequiredChipsForUpgrade(level);
        boolean canAfford = canAffordUpgrade(rc, level);
        boolean respectSaving = shouldRespectSavingState(rc, level);
        
        // Add chip information
        indicator += " | Chips: " + currentChips;
        if (level < 3) {
            indicator += "/" + requiredChips;
        }
        
        // Add upgrade status
        if (level >= 3) {
            indicator += " | Max level";
        } else if (canAfford && !respectSaving) {
            indicator += " | Ready to upgrade";
        } else if (canAfford && respectSaving && savingTurns > 0) {
            indicator += " | Ready (saving " + savingTurns + " turns)";
        } else if (canAfford) {
            indicator += " | Ready to upgrade";
        } else {
            int needed = requiredChips - currentChips;
            indicator += " | Need " + needed + " more chips";
        }
        
        // Add saving state if active and relevant
        if (savingTurns > 0 && respectSaving) {
            indicator += " | Saving " + savingTurns + " turns";
        }
        
        rc.setIndicatorString(indicator);
    }
    
    /**
     * Determine if tower should respect the global saving state for upgrade decisions.
     * Towers with chips >= upgrade threshold can upgrade autonomously.
     * Towers with chips >= AUTONOMOUS_UPGRADE_THRESHOLD ignore saving state completely.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return true if should respect saving state, false if can upgrade autonomously
     */
    private boolean shouldRespectSavingState(RobotController rc, int level) {
        int currentChips = rc.getChips();
        
        // High threshold override: towers with massive surpluses ignore saving completely
        if (currentChips >= TowerUpgradeConstants.AUTONOMOUS_UPGRADE_THRESHOLD) {
            return false;
        }
        
        // If tower has chips >= upgrade threshold, allow autonomous upgrade
        int requiredChips = getRequiredChipsForUpgrade(level);
        if (requiredChips > 0 && currentChips >= requiredChips) {
            return false; // Can afford upgrade, ignore saving state
        }
        
        // Otherwise, respect saving state
        return true;
    }
    
    /**
     * Aggressively attempts to upgrade if resources allow. Towers upgrade as soon as eligible unless saving.
     * After a successful upgrade, broadcast TOWER_BUILT (3333) and a defense-tower-count message.
     * @param rc RobotController instance
     */
    private void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        if (level >= 3) return; // already max

        if (!canAffordUpgrade(rc, level)) {
            int currentChips = rc.getChips();
            int requiredChips = getRequiredChipsForUpgrade(level);
            System.out.println("[DEFENSE UPGRADE] Tower at " + rc.getLocation() + 
                             " cannot afford upgrade: chips=" + currentChips + 
                             " < required=" + requiredChips + " (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        MapLocation myLoc = rc.getLocation();
        if (!rc.canUpgradeTower(myLoc)) {
            System.out.println("[DEFENSE UPGRADE] Tower at " + myLoc + 
                             " cannot upgrade: canUpgradeTower() returned false (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        try {
            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Defense Tower Upgraded to L" + (level + 1));
            System.out.println("Upgraded Defense Tower at " + myLoc + " to L" + (level + 1));
            broadcastTowerUpgrade(rc);
            broadcastDefenseTowerCount(rc);
        } catch (GameActionException e) {
            System.out.println("[DEFENSE UPGRADE FAILED] Tower at " + rc.getLocation() + 
                             " failed to upgrade from L" + level + " to L" + (level + 1) + 
                             ": " + e.getMessage());
        }
    }
    
    /**
     * Get the chip cost required to upgrade from the current level to the next level.
     * @param currentLevel Current tower level (1, 2, or 3)
     * @return Chip cost for upgrade, or 0 if already at max level
     */
    private int getUpgradeCost(int currentLevel) {
        switch (currentLevel) {
            case 1:
                return TowerUpgradeConstants.UPGRADE_L1_TO_L2_COST;
            case 2:
                return TowerUpgradeConstants.UPGRADE_L2_TO_L3_COST;
            case 3:
                return 0; // Already at max level
            default:
                return 0;
        }
    }
    
    /**
     * Get the total chips required (cost + safety buffer) to upgrade from current level.
     * @param currentLevel Current tower level (1, 2, or 3)
     * @return Total chips required (cost + buffer), or 0 if already at max level
     */
    private int getRequiredChipsForUpgrade(int currentLevel) {
        int upgradeCost = getUpgradeCost(currentLevel);
        return upgradeCost > 0 ? upgradeCost + TowerUpgradeConstants.SAFETY_BUFFER : 0;
    }
    
    /**
     * Check if tower can afford the upgrade with safety buffer.
     * Uses level-dependent costs: 2,500 for L1→L2, 5,000 for L2→L3.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return true if can afford upgrade with safety buffer
     */
    private boolean canAffordUpgrade(RobotController rc, int level) {
        int requiredChips = getRequiredChipsForUpgrade(level);
        if (requiredChips == 0) {
            return false; // Already at max level
        }
        return rc.getChips() >= requiredChips;
    }
    
    /**
     * Broadcast tower upgrade event (TOWER_BUILT message).
     * @param rc RobotController instance
     */
    private void broadcastTowerUpgrade(RobotController rc) {
        try {
            rc.broadcastMessage(3333);
        } catch (Exception ignored) {
            // best-effort
        }
    }
    
    /**
     * Broadcast defense tower count update.
     * Uses GameConstants.DEFENSE_TOWER_MESSAGE_BASE (8000) for consistency.
     * @param rc RobotController instance
     */
    private void broadcastDefenseTowerCount(RobotController rc) {
        try {
            int defenseCount = Math.max(RobotPlayer.getGlobalDefenseTowerCount(), 1);
            rc.broadcastMessage(GameConstants.DEFENSE_TOWER_MESSAGE_BASE + defenseCount);
        } catch (Exception ignored) {
            // best-effort
        }
    }
}

