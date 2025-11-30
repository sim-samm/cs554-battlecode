package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Builds indicator strings for towers showing resource status and quotas.
 */
public class TowerIndicatorBuilder {
    
    private static final int SOLDIER_UTILITY_QUOTA = 2;
    private static final int MOPPER_UTILITY_QUOTA = 2;
    
    private final TowerQuotaManager quotaManager;
    
    public TowerIndicatorBuilder(TowerQuotaManager quotaManager) {
        this.quotaManager = quotaManager;
    }
    
    /**
     * Build indicator string showing paint/chip status and quotas.
     * @param rc RobotController instance
     * @return Formatted indicator string
     */
    public String buildIndicator(RobotController rc) throws GameActionException {
        int currentChipsForIndicator = rc.getChips();
        int currentPaintForIndicator = rc.getPaint();
        int splasherQuotaForIndicator = quotaManager.calculateSplasherQuota(rc);
        int splasherCountForIndicator = quotaManager.getCurrentSplasherCount(rc);
        int soldierCountForIndicator = quotaManager.getGlobalSoldierCount(rc);
        int mopperCountForIndicator = quotaManager.getGlobalMopperCount(rc);
        return String.format("Chips: %d | Paint: %d | Splasher: %d/%d | Soldier: %d/%d | Mopper: %d/%d | Saving: %s",
            currentChipsForIndicator, currentPaintForIndicator,
            splasherCountForIndicator, splasherQuotaForIndicator,
            soldierCountForIndicator, SOLDIER_UTILITY_QUOTA,
            mopperCountForIndicator, MOPPER_UTILITY_QUOTA,
            RobotPlayer.savingChips);
    }
}

