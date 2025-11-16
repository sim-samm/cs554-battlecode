package robotplayer;

import battlecode.common.*;

public class MoneyTowerFunctions {
    // Chip generation by level [Level1, Level2, Level3] - for indicator only
    private static final int[] CHIPS_PER_TURN = {20, 30, 40};

    // Saving signal variables
    private static int savingTurns = 0; // Each tower tracks its saving state

    /**
     * Main execution method for money tower turns.
     * Handles indicators and saving logic (chip gen is passive).
     * Should be called by RobotPlayer each turn.
     */
    public static void runMoneyTower(RobotController rc, boolean allRuinsClaimed, boolean receivedSaveSignal) throws GameActionException {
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

        // Attempt upgrade only if all ruins claimed, not in save mode, and enough chips
        if (allRuinsClaimed && savingTurns == 0) {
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
     * Updates indicator string with level, chip output, upgrade/saving status.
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
     * Upgrade the tower if out of ruins, not saving, and enough chips. Called from runMoneyTower().
     */
    private static void attemptUpgrade(RobotController rc) throws GameActionException {
        int level = getTowerLevel(rc);
        MapLocation myLoc = rc.getLocation();
        int upgradeCost = 0;
        if (level == 1) upgradeCost = 2500;
        if (level == 2) upgradeCost = 5000;
        // Only try upgrade if not max level, enough chips, and can upgrade
        if (level < 3 && rc.getChips() >= upgradeCost && rc.canUpgradeTower(myLoc)) {

            rc.upgradeTower(myLoc);
            rc.setIndicatorString("Money Tower Upgraded to L" + (level+1));
            System.out.println("Upgraded Money Tower at " + myLoc);

    }
        
}
}