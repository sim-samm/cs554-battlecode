package robotplayer;

import battlecode.common.*;


/*

// To DO LIST: FIX the Money Tower
// wait for several rounds at the start stage, then
// upgraded the Money tower, (since we already have a lot of money),
// we do not need to wait for all ruins to get occupied then upgraded the tower.
//
*/
public class MoneyTowerFunctions {
    // Chip generation by level [Level1, Level2, Level3] - for indicator only
    private static final int[] CHIPS_PER_TURN = {20, 30, 40};

    // Saving signal variables
    private static int savingTurns = 0; // Each tower tracks its saving state

    /**
     * Main execution method for money tower turns.
     *  Handles indicator/saving/upgrade logic. 
     *  Soldiers/swappers decide which towers to build.
     *  Should be called by RobotPlayer each turn.
     *  Money Tower upgrades are attempted aggressively, not dependent on all ruins being occupied
     */

    public static void runMoneyTower(RobotController rc, boolean receivedSaveSignal) throws GameActionException {
        int level = getTowerLevel(rc);

        // If received a save-chips signal, enter saving mode for 30 turns
        if (receivedSaveSignal) {
            savingTurns = 30; // Suggested duration
        }

        // Update saving state each turn if active
        if (savingTurns > 0) {
            savingTurns--;
        }

        updateIndicator(rc, level);

        // Upgrade whenever possible unless in saving mode
        if (savingTurns == 0) {
            attemptUpgrade(rc);
        }
    }

    /**
     * Gets the tower's level (1, 2, or 3).
     */
    private static int getTowerLevel(RobotController rc) {
        UnitType type = rc.getType();
        if (type == UnitType.LEVEL_THREE_MONEY_TOWER) return 3;
        if (type == UnitType.LEVEL_TWO_MONEY_TOWER) return 2;
        return 1;
    }

    /**
     * Updates indicator string with level, chips/turn, saving state.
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
     * Attempts to upgrade the tower immediately if allowed and not at max level.
     * No checks for chip count or ruin occupancy needed. Chip supply assumed ample.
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