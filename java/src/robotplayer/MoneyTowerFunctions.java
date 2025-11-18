package robotplayer;

import battlecode.common.*;

public class MoneyTowerFunctions {
    // Chip generation by level (for indicator only)
    private static final int[] CHIPS_PER_TURN = {20, 30, 40};
    
    private static int savingTurns = 0; // Each tower tracks its saving state.
    
    /**
     * Called by RobotPlayer each turn. Aggressively upgrades Money Tower whenever eligible.
     * Saving mode (upon signal) can temporarily pause upgrades.
     */
    public static void runMoneyTower(RobotController rc, boolean receivedSaveSignal) throws GameActionException {
        int level = getTowerLevel(rc);
        
        // Enter saving mode if signaled
        if (receivedSaveSignal) {
            savingTurns = 30;
        }
        if (savingTurns > 0) {
            savingTurns--;
        }
        
        updateIndicator(rc, level);
        // Upgrade whenever possible, unless in saving mode
        if (savingTurns == 0) {
            attemptUpgrade(rc);
        }
    }
    
    /**
     * Returns this tower's current level (1, 2, 3).
     */
    private static int getTowerLevel(RobotController rc) {
        UnitType type = rc.getType();
        if (type == UnitType.LEVEL_THREE_MONEY_TOWER) return 3;
        if (type == UnitType.LEVEL_TWO_MONEY_TOWER) return 2;
        return 1;
    }

    /**
     * Updates indicator string for tower: level, chips/turn, and (if active) saving state.
     */
    private static void updateIndicator(RobotController rc, int level) {
        StringBuilder indicator = new StringBuilder("Money Tower L");
        indicator.append(level);
        indicator.append(" | Chips/turn: ").append(CHIPS_PER_TURN[Math.max(0, Math.min(level - 1, CHIPS_PER_TURN.length - 1))]);
        if (savingTurns > 0) {
            indicator.append(" | Saving: ").append(savingTurns).append(" turns");
        }
        rc.setIndicatorString(indicator.toString());
    }
    
    /**
     * Aggressively attempts to upgrade, regardless of chip pool or other global status.
     * Towers upgrade as soon as they are eligible (unless saving mode is active).
     */
    private static void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = getTowerLevel(rc);
        MapLocation myLoc = rc.getLocation();
        // Only try upgrade if below max level and upgrade API allows
        if (level < 3 && rc.canUpgradeTower(myLoc)) {
            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Money Tower Upgraded to L" + (level + 1));
            System.out.println("Upgraded Money Tower at " + myLoc);
        }
    }
}
