package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;

/**
 * Handler for Paint Tower unit type.
 * Manages paint tower behavior including upgrades and paint generation.
 * 
 * This class extends BaseTowerHandler and implements the UnitHandler interface,
 * providing polymorphic behavior for Paint Tower units in the Battlecode game.
 */
public class PaintTowerHandler extends BaseTowerHandler {
    
    // Paint generation per turn at each level (for indicator/display).
    private static final int[] PAINTS_PER_TURN = {20, 30, 40};
    
    /**
     * Runs the paint-specific logic for a Paint Tower.
     * Handles upgrade logic and paint-specific indicator updates.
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
            updatePaintIndicator(rc, level);
            return;
        }

        // Normal behavior: update paint-specific indicator and attempt upgrade when possible
        updatePaintIndicator(rc, level);
        attemptUpgrade(rc);
    }
    
    /**
     * Updates paint-specific indicator string with diagnostic information.
     * Shows tower level, paint generation, chip status, and upgrade readiness.
     * @param rc RobotController instance
     * @param level Tower level (1, 2, or 3)
     */
    private void updatePaintIndicator(RobotController rc, int level) throws GameActionException {
        String base = "Paint Tower L" + level + 
            " | Paint/turn: " + PAINTS_PER_TURN[Math.max(0, Math.min(level - 1, PAINTS_PER_TURN.length - 1))];
        String status = buildUpgradeStatusIndicator(rc, level);
        rc.setIndicatorString(base + status);
    }
    
    /**
     * Aggressively attempts to upgrade if resources allow. Towers upgrade as soon as eligible unless saving.
     * After a successful upgrade, broadcast TOWER_BUILT (3333) and a paint-tower-count message to help propagation.
     * @param rc RobotController instance
     */
    private void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        if (level >= 3) return; // already max

        if (!canAffordUpgrade(rc, level)) {
            int currentChips = rc.getChips();
            int requiredChips = getRequiredChipsForUpgrade(level);
            System.out.println("[PAINT UPGRADE] Tower at " + rc.getLocation() + 
                             " cannot afford upgrade: chips=" + currentChips + 
                             " < required=" + requiredChips + " (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        MapLocation myLoc = rc.getLocation();
        if (!rc.canUpgradeTower(myLoc)) {
            System.out.println("[PAINT UPGRADE] Tower at " + myLoc + 
                             " cannot upgrade: canUpgradeTower() returned false (L" + level + "→L" + (level + 1) + ")");
            return;
        }

        try {
            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Paint Tower Upgraded to L" + (level + 1));
            System.out.println("Upgraded Paint Tower at " + myLoc + " to L" + (level + 1));
            broadcastTowerUpgrade(rc);
            broadcastPaintTowerCount(rc);
        } catch (GameActionException e) {
            System.out.println("[PAINT UPGRADE FAILED] Tower at " + rc.getLocation() + 
                             " failed to upgrade from L" + level + " to L" + (level + 1) + 
                             ": " + e.getMessage());
        }
    }
    
    /**
     * Broadcast paint tower count update.
     * @param rc RobotController instance
     */
    private void broadcastPaintTowerCount(RobotController rc) {
        try {
            int paintCount = Math.max(RobotPlayer.getGlobalPaintTowerCount(), 1);
            rc.broadcastMessage(7000 + paintCount);
        } catch (Exception ignored) {
            // best-effort
        }
    }
}

