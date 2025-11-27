package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Manages unit counting and quota calculations for towers.
 */
public class TowerQuotaManager {
    
    /**
     * Count nearby allied Splashers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Splashers
     */
    public int countNearbySplashers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (robot.type == UnitType.SPLASHER) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count nearby allied Moppers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Moppers
     */
    public int countNearbyMoppers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (robot.type == UnitType.MOPPER) {
                    count++;
                }
            }
        }
        return count;
    }
    
    /**
     * Count nearby allied Soldiers within sensor range.
     * @param rc The RobotController instance
     * @return Count of nearby allied Soldiers
     */
    public int countNearbySoldiers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                if (robot.type == UnitType.SOLDIER) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count nearby allied towers.
     * @param rc The RobotController instance
     * @return Count of nearby allied towers
     */
    public int countNearbyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                UnitType type = robot.type;
                boolean isTower = type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                                type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                                type == UnitType.LEVEL_THREE_PAINT_TOWER ||
                                type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                                type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                                type == UnitType.LEVEL_THREE_MONEY_TOWER ||
                                type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                                type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                                type == UnitType.LEVEL_THREE_DEFENSE_TOWER;
                if (isTower) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count nearby Money towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Money towers
     */
    public int countNearbyMoneyTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                UnitType type = robot.type;
                if (type == UnitType.LEVEL_ONE_MONEY_TOWER ||
                    type == UnitType.LEVEL_TWO_MONEY_TOWER ||
                    type == UnitType.LEVEL_THREE_MONEY_TOWER) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count nearby Paint towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Paint towers
     */
    public int countNearbyPaintTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                UnitType type = robot.type;
                if (type == UnitType.LEVEL_ONE_PAINT_TOWER ||
                    type == UnitType.LEVEL_TWO_PAINT_TOWER ||
                    type == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Count nearby Defense towers (all levels).
     * @param rc The RobotController instance
     * @return Count of nearby Defense towers
     */
    public int countNearbyDefenseTowers(RobotController rc) throws GameActionException {
        int count = 0;
        RobotInfo[] nearbyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        if (nearbyRobots != null) {
            for (RobotInfo robot : nearbyRobots) {
                UnitType type = robot.type;
                if (type == UnitType.LEVEL_ONE_DEFENSE_TOWER ||
                    type == UnitType.LEVEL_TWO_DEFENSE_TOWER ||
                    type == UnitType.LEVEL_THREE_DEFENSE_TOWER) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Calculate the minimum Splasher quota based on tower count and game state.
     * Quota formula: 1-2 Splashers per tower, with dynamic adjustments for late game and large maps.
     * @param rc The RobotController instance
     * @return Minimum number of Splashers that should be maintained
     */
    public int calculateSplasherQuota(RobotController rc) throws GameActionException {
        int towerCount = countNearbyTowers(rc);
        // Base quota: at least 1 per tower, minimum 1
        int baseQuota = Math.max(1, towerCount);
        
        // Dynamic adjustments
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
        
        return baseQuota + dynamicAdjustment;
    }

    /**
     * Get the current Splasher count using local sensing and message-based estimates.
     * Combines nearby Splashers with global count from messages for best estimate.
     * @param rc The RobotController instance
     * @return Best estimate of current Splasher count
     */
    public int getCurrentSplasherCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbySplashers(rc);
        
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
    public int getGlobalMopperCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbyMoppers(rc);
        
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
    public int getGlobalSoldierCount(RobotController rc) throws GameActionException {
        int nearbyCount = countNearbySoldiers(rc);
        
        // If we have a global count from messages, use the maximum of local and global
        // This ensures we don't underestimate due to sensing limitations
        // Note: Currently no message-based Soldier count tracking, using local count only
        return nearbyCount;
    }
}

