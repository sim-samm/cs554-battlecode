package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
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
        
        String base = indicatorBuilder.buildIndicator(rc, enemyCount, singleHit, aoeHit);
        String status = buildUpgradeStatusIndicator(rc, level);
        rc.setIndicatorString(base + status);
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

