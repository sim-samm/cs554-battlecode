package robotplayer.tower;

import battlecode.common.*;
import robotplayer.common.QuotaCalculator;

/**
 * Manages unit counting and quota calculations for towers.
 * Delegates to QuotaCalculator for quota calculations and count retrieval.
 */
public class TowerQuotaManager {
    
    /**
     * Calculate the minimum Splasher quota based on tower count and game state.
     * Quota formula: 1-2 Splashers per tower, with dynamic adjustments for late game and large maps.
     * @param rc The RobotController instance
     * @return Minimum number of Splashers that should be maintained
     */
    public int calculateSplasherQuota(RobotController rc) throws GameActionException {
        return QuotaCalculator.calculateMinimumSplasherQuota(rc);
    }

    /**
     * Get the current Splasher count using local sensing and message-based estimates.
     * Combines nearby Splashers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current Splasher count
     */
    public int getCurrentSplasherCount(RobotController rc) throws GameActionException {
        return QuotaCalculator.getCurrentSplasherCount(rc);
    }

    /**
     * Get the current global Mopper count using local sensing and message-based estimates.
     * Combines nearby Moppers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Mopper count
     */
    public int getGlobalMopperCount(RobotController rc) throws GameActionException {
        return QuotaCalculator.getGlobalMopperCount(rc);
    }
    
    /**
     * Get the current global Soldier count using local sensing and message-based estimates.
     * Combines nearby Soldiers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Soldier count
     */
    public int getGlobalSoldierCount(RobotController rc) throws GameActionException {
        return QuotaCalculator.getGlobalSoldierCount(rc);
    }
}

