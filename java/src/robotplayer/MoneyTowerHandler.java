package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
import robotplayer.common.TowerUpgradeConstants;
import robotplayer.common.GameConstants;

/**
 * Handler for Money Tower unit type.
 * Manages money tower behavior including upgrades and chip generation.
 * 
 * This class extends BaseTowerHandler and implements the UnitHandler interface,
 * providing polymorphic behavior for Money Tower units in the Battlecode game.
 */
public class MoneyTowerHandler extends BaseTowerHandler {
    
    // Chip generation per turn at each level (for indicator/display).
    private static final int[] CHIPS_PER_TURN = {20, 30, 40};
    
    // Each tower tracks its saving state as an instance variable.
    // This is tower-specific state that doesn't need team-wide synchronization.
    // This fixes the critical static state anti-pattern from MoneyTowerFunctions.
    private int savingTurns = 0;
    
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
     * Runs the money-specific logic for a Money Tower.
     * Handles upgrade logic and money-specific indicator updates.
     * Upgrade decisions are now autonomous based on local chip reserves.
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
            updateMoneyIndicator(rc, level);
            return;
        }

        // Normal behavior: update money-specific indicator and attempt upgrade when possible
        updateMoneyIndicator(rc, level);
        attemptUpgrade(rc);
    }
    
    /**
     * Updates money-specific indicator string with diagnostic information.
     * Shows tower level, chip generation, chip status, and upgrade readiness.
     * Matches Paint Tower's detail level for consistency.
     * @param rc RobotController instance
     * @param level Tower level (1, 2, or 3)
     */
    private void updateMoneyIndicator(RobotController rc, int level) throws GameActionException {
        StringBuilder indicator = new StringBuilder("Money Tower L" + level + 
            " | Chips/turn: " + CHIPS_PER_TURN[Math.max(0, Math.min(level - 1, CHIPS_PER_TURN.length - 1))]);
        
        int currentChips = rc.getChips();
        int requiredChips = getRequiredChipsForUpgrade(level);
        boolean canAfford = canAffordUpgrade(rc, level);
        boolean respectSaving = shouldRespectSavingState(rc, level);
        
        // Add chip information
        indicator.append(" | Chips: ").append(currentChips);
        if (level < 3) {
            indicator.append("/").append(requiredChips);
        }
        
        // Add upgrade status
        if (level >= 3) {
            indicator.append(" | Max level");
        } else if (canAfford && !respectSaving) {
            indicator.append(" | Ready to upgrade");
        } else if (canAfford && respectSaving && savingTurns > 0) {
            indicator.append(" | Ready (saving ").append(savingTurns).append(" turns)");
        } else if (canAfford) {
            indicator.append(" | Ready to upgrade");
        } else {
            int needed = requiredChips - currentChips;
            indicator.append(" | Need ").append(needed).append(" more chips");
        }
        
        // Add saving state if active and relevant
        if (savingTurns > 0 && respectSaving) {
            indicator.append(" | Saving ").append(savingTurns).append(" turns");
        }
        
        rc.setIndicatorString(indicator.toString());
    }
    
    /**
     * Aggressively attempts to upgrade if resources allow. Towers upgrade as soon as eligible unless saving.
     * After a successful upgrade, broadcast TOWER_BUILT (3333) and a money-tower-count message to help propagation.
     * Includes robust error handling to prevent 500 bytecode penalty from exceptions.
     * @param rc RobotController instance
     */
    private void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        if (level >= 3) return; // already max

        if (!canAffordUpgrade(rc, level)) {
            int currentChips = rc.getChips();
            int requiredChips = getRequiredChipsForUpgrade(level);
            System.out.println("[MONEY UPGRADE] Tower at " + rc.getLocation() + 
                             " cannot afford upgrade: chips=" + currentChips + 
                             " < required=" + requiredChips + " (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        MapLocation myLoc = rc.getLocation();
        if (!rc.canUpgradeTower(myLoc)) {
            System.out.println("[MONEY UPGRADE] Tower at " + myLoc + 
                             " cannot upgrade: canUpgradeTower() returned false (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        try {
            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Money Tower Upgraded to L" + (level + 1));
            System.out.println("Upgraded Money Tower at " + myLoc + " to L" + (level + 1));
            broadcastTowerUpgrade(rc);
            broadcastMoneyTowerCount(rc);
        } catch (GameActionException e) {
            System.out.println("[MONEY UPGRADE FAILED] Tower at " + rc.getLocation() + 
                             " failed to upgrade from L" + level + " to L" + (level + 1) + 
                             ": " + e.getMessage());
        }
    }
    
    /**
     * Get the chip cost required to upgrade from the current level to the next level.
     * Uses shared constants from TowerUpgradeConstants.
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
     * Uses shared constants from TowerUpgradeConstants.
     * @param currentLevel Current tower level (1, 2, or 3)
     * @return Total chips required (cost + buffer), or 0 if already at max level
     */
    private int getRequiredChipsForUpgrade(int currentLevel) {
        int upgradeCost = getUpgradeCost(currentLevel);
        return upgradeCost > 0 ? upgradeCost + TowerUpgradeConstants.SAFETY_BUFFER : 0;
    }
    
    /**
     * Check if tower can afford the upgrade with safety buffer.
     * Uses level-dependent costs: 3,000 for L1→L2, 5,500 for L2→L3.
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
     * Wrapped in try-catch for best-effort delivery (prevents exceptions).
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
     * Broadcast money tower count update.
     * Uses GameConstants.MONEY_TOWER_MESSAGE_BASE (6000) for consistency.
     * Wrapped in try-catch for best-effort delivery (prevents exceptions).
     * @param rc RobotController instance
     */
    private void broadcastMoneyTowerCount(RobotController rc) {
        try {
            int moneyCount = Math.max(RobotPlayer.getGlobalMoneyTowerCount(), 1);
            rc.broadcastMessage(GameConstants.MONEY_TOWER_MESSAGE_BASE + moneyCount);
        } catch (Exception ignored) {
            // best-effort
        }
    }
}

