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
    
    // Each tower tracks its saving state as an instance variable.
    // This is tower-specific state that doesn't need team-wide synchronization.
    private int savingTurns = 0;
    
    /**
     * Runs the paint-specific logic for a Paint Tower.
     * Handles upgrade logic and paint-specific indicator updates.
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If a game action fails
     */
    @Override
    protected void runTowerSpecificLogic(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        
        // If we receive an explicit save signal, set a short saving window
        if (RobotPlayer.savingChips) {
            savingTurns = Math.max(savingTurns, 2);
        }

        // If saving is active, count down and only update paint-specific indicator
        if (savingTurns > 0) {
            savingTurns--;
            updatePaintIndicator(rc, level);
            return;
        }

        // Normal behavior: update paint-specific indicator and attempt upgrade when possible
        updatePaintIndicator(rc, level);
        attemptUpgrade(rc);
    }
    
    /**
     * Updates paint-specific indicator string for tower level, paints per turn, and active saving state.
     * @param rc RobotController instance
     * @param level Tower level (1, 2, or 3)
     */
    private void updatePaintIndicator(RobotController rc, int level) throws GameActionException {
        StringBuilder indicator = new StringBuilder("Paint Tower L" + level + " Paint/turn " +
            PAINTS_PER_TURN[Math.max(0, Math.min(level - 1, PAINTS_PER_TURN.length - 1))]);
        if (savingTurns > 0) {
            indicator.append(" | Saving ").append(savingTurns).append(" turns");
        }
        rc.setIndicatorString(indicator.toString());
    }
    
    /**
     * Aggressively attempts to upgrade if resources allow. Towers upgrade as soon as eligible unless saving.
     * After a successful upgrade, broadcast TOWER_BUILT (3333) and a paint-tower-count message to help propagation.
     * @param rc RobotController instance
     */
    private void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = TowerUtils.getTowerLevel(rc.getType());
        if (level >= 3) return; // already max

        if (!canUpgradeWithSafetyBuffer(rc, level)) return;

        MapLocation myLoc = rc.getLocation();
        if (!rc.canUpgradeTower(myLoc)) return;

        try {
            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Paint Tower Upgraded to L" + (level + 1));
            System.out.println("Upgraded Paint Tower at " + myLoc + " to L" + (level + 1));
            broadcastTowerUpgrade(rc);
            broadcastPaintTowerCount(rc);
        } catch (GameActionException e) {
            System.out.println("[PAINT UPGRADE FAILED] " + e.getMessage());
        }
    }
    
    /**
     * Check if tower can upgrade with safety buffer.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return true if can upgrade with safety buffer
     */
    private boolean canUpgradeWithSafetyBuffer(RobotController rc, int level) {
        // Safety buffer (tunable): require this many extra chips above nominal upgrade need
        final int SAFETY_BUFFER = 500;
        final int NOMINAL_UPGRADE_COST = 1000; // adjust if your rules differ
        return rc.getChips() >= NOMINAL_UPGRADE_COST + SAFETY_BUFFER;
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

