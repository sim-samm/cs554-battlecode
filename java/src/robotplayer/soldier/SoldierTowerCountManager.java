package robotplayer.soldier;

import battlecode.common.*;
import robotplayer.RobotPlayer;
import robotplayer.common.TowerUtils;
import robotplayer.common.GameConstants;

/**
 * Manages tower count updates and global count synchronization.
 * Updates global tower counts in RobotPlayer and broadcasts count updates to towers.
 * 
 * This is a utility class and cannot be instantiated.
 */
final class SoldierTowerCountManager {

    /**
     * Updates global tower counts and broadcasts count update message.
     * 
     * @param rc The RobotController instance
     * @param priorityTower The type of tower that was built
     * @param soldierID The ID of the soldier for logging
     */
    static void updateTowerCounts(RobotController rc, UnitType priorityTower, int soldierID) throws GameActionException {
        String category = TowerUtils.getTowerCategory(priorityTower);
        int towerCountMessageValue = -1;
        
        if (category.equals(GameConstants.TOWER_CATEGORY_MONEY)) {
            towerCountMessageValue = updateMoneyTowerCount();
        } else if (category.equals(GameConstants.TOWER_CATEGORY_PAINT)) {
            towerCountMessageValue = updatePaintTowerCount();
        } else if (category.equals(GameConstants.TOWER_CATEGORY_DEFENSE)) {
            towerCountMessageValue = updateDefenseTowerCount();
        }
        
        // Broadcast tower count update to nearby towers immediately after updating counts
        // This ensures towers receive the updated count and can rebroadcast to all towers
        if (towerCountMessageValue >= 6000 && towerCountMessageValue < 9000) {
            SoldierMessaging.broadcastTowerCountUpdateSafely(rc, towerCountMessageValue, soldierID, priorityTower);
        }
    }

    /**
     * Helper function: updateMoneyTowerCount
     * Updates the global money tower count and returns the message value.
     * 
     * @return Message value (6000 + updated count) or -1 if update failed
     */
    private static int updateMoneyTowerCount() {
        int currentMoneyCount = RobotPlayer.getGlobalMoneyTowerCount();
        int newCount = (currentMoneyCount >= 0 ? currentMoneyCount : 0) + 1;
        RobotPlayer.setGlobalMoneyTowerCount(newCount);
        return GameConstants.MONEY_TOWER_MESSAGE_BASE + newCount;
    }

    /**
     * Helper function: updatePaintTowerCount
     * Updates the global paint tower count and returns the message value.
     * 
     * @return Message value (7000 + updated count) or -1 if update failed
     */
    private static int updatePaintTowerCount() {
        int currentPaintCount = RobotPlayer.getGlobalPaintTowerCount();
        int newCount = (currentPaintCount >= 0 ? currentPaintCount : 0) + 1;
        RobotPlayer.setGlobalPaintTowerCount(newCount);
        return GameConstants.PAINT_TOWER_MESSAGE_BASE + newCount;
    }

    /**
     * Helper function: updateDefenseTowerCount
     * Updates the global defense tower count and returns the message value.
     * 
     * @return Message value (8000 + updated count) or -1 if update failed
     */
    private static int updateDefenseTowerCount() {
        int currentDefenseCount = RobotPlayer.getGlobalDefenseTowerCount();
        int newCount = (currentDefenseCount >= 0 ? currentDefenseCount : 0) + 1;
        RobotPlayer.setGlobalDefenseTowerCount(newCount);
        return GameConstants.DEFENSE_TOWER_MESSAGE_BASE + newCount;
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierTowerCountManager() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

