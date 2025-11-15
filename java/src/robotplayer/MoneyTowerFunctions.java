package robotplayer;

import battlecode.common.*;

/* Money towers passively generate chips for the team each turn.
 * Chip generation rate increases with tower level
 */

public class MoneyTowerFunctions {
// Chip generation by level [Level1, Level2, Level3]
    private static final int[] CHIPS_PER_TURN = {20, 30, 40};

    /**
     * Main execution method for money tower turns.
     * Handles chip generation and updates status indicator.
     */
    public static void runMoneyTower(RobotController rc) throws GameActionException{    
        int level = getTowerLevel(rc);
        generateChips(rc, level);
        updateIndicator(rc, level);
    }

    /**
     * Generates chips for the team according to this tower's level.
     */
    private static void generateChips(RobotController rc, int level) throws GameActionException{
        int toAdd = CHIPS_PER_TURN[Math.max(0, Math.min(level - 1, CHIPS_PER_TURN.length - 1))];
        // Add chips to global team pool - change method as appropriate for your engine
        rc.addTeamChips(toAdd);
    }
    
    /**
     * Gets the tower's current level (1, 2, or 3).
     * Mirrors DefenseTowerFunctions logic.
     */
    private static int getTowerLevel(RobotController rc) {
        UnitType type = rc.getType();
        if (type == UnitType.LEVEL_THREE_MONEY_TOWER) return 3;
        if (type == UnitType.LEVEL_TWO_MONEY_TOWER) return 2;
        return 1;
    }

    /**
     * Updates the tower's indicator string with current money generation and status.
     */
    private static void updateIndicator(RobotController rc, int level) {
        StringBuilder indicator = new StringBuilder("Money Tower L");
        indicator.append(level);
        indicator.append(" | Chips/turn: ").append(CHIPS_PER_TURN[Math.max(0, Math.min(level - 1, CHIPS_PER_TURN.length - 1))]);
        rc.setIndicatorString(indicator.toString());
    }

    /**
     * Attempts to upgrade the tower to the next level if resources are available.
     * Typically called by an adjacent robot, not from this function.
     */
    public static boolean attemptUpgrade(RobotController rc, MapLocation towerLocation)
            throws GameActionException {
        if (!rc.canUpgradeTower(towerLocation)) {
            return false;
        }
        rc.upgradeTower(towerLocation);
        System.out.println("Upgraded money tower at " + towerLocation);
        return true;
    }

}
