package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;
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
        String base = "Money Tower L" + level + 
            " | Chips/turn: " + CHIPS_PER_TURN[Math.max(0, Math.min(level - 1, CHIPS_PER_TURN.length - 1))];
        String status = buildUpgradeStatusIndicator(rc, level);
        rc.setIndicatorString(base + status);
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

