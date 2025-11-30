package robotplayer.common;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Utility class for calculating unit quotas and retrieving global counts.
 * Provides static methods to calculate quotas and combine local/global counts.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class QuotaCalculator {
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private QuotaCalculator() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
    
    /**
     * Calculate base quota from tower count.
     * Base quota: at least 1 per tower, minimum 1.
     * @param towerCount Number of nearby towers
     * @return Base quota value
     */
    public static int calculateBaseQuota(int towerCount) {
        return Math.max(1, towerCount);
    }
    
    /**
     * Calculate dynamic adjustment to quota based on game state.
     * Adjustments include late game boost (after round 500) and large map boost.
     * @param rc The RobotController instance
     * @return Dynamic adjustment value (0 or more)
     */
    public static int calculateDynamicAdjustment(RobotController rc) {
        int dynamicAdjustment = 0;
        int roundNum = rc.getRoundNum();
        
        // Late game boost: increase quota after round 500
        if (roundNum > 500) {
            dynamicAdjustment += 1;
        }
        
        // Large map boost: increase quota for larger maps
        int mapWidth = rc.getMapWidth();
        int mapHeight = rc.getMapHeight();
        int mapSize = mapWidth * mapHeight;
        int largeMapThreshold = 400; // Adjust based on typical map sizes
        if (mapSize > largeMapThreshold) {
            dynamicAdjustment += 1;
        }
        
        return dynamicAdjustment;
    }
    
    /**
     * Calculate the minimum Splasher quota based on tower count and game state.
     * Quota formula: 1-2 Splashers per tower, with dynamic adjustments for late game and large maps.
     * @param rc The RobotController instance
     * @return Minimum number of Splashers that should be maintained
     */
    public static int calculateMinimumSplasherQuota(RobotController rc) throws GameActionException {
        int towerCount = UnitCounter.countNearbyTowers(rc);
        int baseQuota = calculateBaseQuota(towerCount);
        int dynamicAdjustment = calculateDynamicAdjustment(rc);
        return baseQuota + dynamicAdjustment;
    }
    
    /**
     * Get the current Splasher count using local sensing and message-based estimates.
     * Combines nearby Splashers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current Splasher count
     */
    public static int getCurrentSplasherCount(RobotController rc) throws GameActionException {
        int nearbyCount = UnitCounter.countNearbySplashers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        if (RobotPlayer.globalSplasherCount >= 0) {
            return Math.max(nearbyCount, RobotPlayer.globalSplasherCount);
        }
        
        // If no global count available, use local count
        return nearbyCount;
    }
    
    /**
     * Get the current global Mopper count using local sensing and message-based estimates.
     * Combines nearby Moppers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Mopper count
     */
    public static int getGlobalMopperCount(RobotController rc) throws GameActionException {
        int nearbyCount = UnitCounter.countNearbyMoppers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        if (RobotPlayer.globalMopperCount >= 0) {
            return Math.max(nearbyCount, RobotPlayer.globalMopperCount);
        }
        
        // If no global count available, use local count
        return nearbyCount;
    }
    
    /**
     * Get the current global Soldier count using local sensing and message-based estimates.
     * Combines nearby Soldiers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current global Soldier count
     */
    public static int getGlobalSoldierCount(RobotController rc) throws GameActionException {
        int nearbyCount = UnitCounter.countNearbySoldiers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        // Note: Currently no message-based Soldier count tracking, using local count only
        return nearbyCount;
    }
}

