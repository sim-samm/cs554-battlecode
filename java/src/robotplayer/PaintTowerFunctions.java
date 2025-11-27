package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUtils;

public class PaintTowerFunctions {
    // Paint generation per turn at each level (for indicator/display).
    private static final int[] PAINTS_PER_TURN = {20, 30, 40};
    private static int savingTurns = 0;  // Each tower tracks its saving state.

    // Called by RobotPlayer each turn. Aggressively upgrades Paint Tower whenever eligible.
    // Saving mode upon signal can temporarily pause upgrades.
    public static void runPaintTowerRobotController(RobotController rc, boolean receivedSaveSignal) throws GameActionException {
        int level = getTowerLevel(rc);
        // If we receive an explicit save signal, set a short saving window
        if (receivedSaveSignal) {
            savingTurns = Math.max(savingTurns, 2);
        }

        // If saving is active, count down and only update indicator
        if (savingTurns > 0) {
            savingTurns--;
            updateIndicator(rc, level);
            return;
        }

        // Normal behavior: update indicator and attempt upgrade when possible
        updateIndicator(rc, level);
        attemptUpgrade(rc);
    }

    // Returns this tower's current level: 1, 2, or 3.
    private static int getTowerLevel(RobotController rc) {
        return TowerUtils.getTowerLevel(rc.getType());
    }

    // Updates indicator string for tower level, paints per turn, and active saving state.
    private static void updateIndicator(RobotController rc, int level) throws GameActionException {
        StringBuilder indicator = new StringBuilder("Paint Tower L" + level + " Paint/turn " +
            PAINTS_PER_TURN[Math.max(0, Math.min(level - 1, PAINTS_PER_TURN.length - 1))]);
        if (savingTurns > 0) {
            indicator.append(" | Saving ").append(savingTurns).append(" turns");
        }
        rc.setIndicatorString(indicator.toString());
    }

    // Aggressively attempts to upgrade if resources allow. Towers upgrade as soon as eligible unless saving.
    // After a successful upgrade, broadcast TOWER_BUILT (3333) and a paint-tower-count message to help propagation.
    private static void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = getTowerLevel(rc);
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
    private static boolean canUpgradeWithSafetyBuffer(RobotController rc, int level) {
        // Safety buffer (tunable): require this many extra chips above nominal upgrade need
        final int SAFETY_BUFFER = 500;
        final int NOMINAL_UPGRADE_COST = 1000; // adjust if your rules differ
        return rc.getChips() >= NOMINAL_UPGRADE_COST + SAFETY_BUFFER;
    }
    
    /**
     * Broadcast tower upgrade event (TOWER_BUILT message).
     * @param rc RobotController instance
     */
    private static void broadcastTowerUpgrade(RobotController rc) {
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
    private static void broadcastPaintTowerCount(RobotController rc) {
        try {
            int paintCount = Math.max(RobotPlayer.getGlobalPaintTowerCount(), 1);
            rc.broadcastMessage(7000 + paintCount);
        } catch (Exception ignored) {
            // best-effort
        }
    }

}