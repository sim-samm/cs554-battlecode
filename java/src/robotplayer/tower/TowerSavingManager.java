package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Manages tower saving state based on quota and macro-saving logic.
 */
public class TowerSavingManager {
    
    private static final int MOPPER_UTILITY_QUOTA = 2;
    
    private final TowerQuotaManager quotaManager;
    
    public TowerSavingManager(TowerQuotaManager quotaManager) {
        this.quotaManager = quotaManager;
    }
    
    /**
     * Check if quota-based saving is needed.
     * @param rc RobotController instance
     * @return true if quota saving is needed
     */
    public boolean isQuotaSavingNeeded(RobotController rc) throws GameActionException {
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        int currentSplasherQuota = quotaManager.calculateSplasherQuota(rc);
        int currentSplasherCount = quotaManager.getCurrentSplasherCount(rc);
        return (currentSplasherCount < currentSplasherQuota) && ((currentChips < 400) || (currentPaint < 300));
    }

    /**
     * Enable saving and broadcast SAVE_CHIPS message.
     * @param rc RobotController instance
     */
    public void enableSaving(RobotController rc) {
        if (!RobotPlayer.savingChips) {
            RobotPlayer.savingChips = true;
            try {
                rc.broadcastMessage(1111);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Disable saving and broadcast STOP_SAVING message.
     * @param rc RobotController instance
     */
    public void disableSaving(RobotController rc) {
        if (RobotPlayer.savingChips) {
            RobotPlayer.savingChips = false;
            try {
                rc.broadcastMessage(2222);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Manage tower saving state based on quota and macro-saving logic.
     * Updates savingChips static variable.
     * @param rc RobotController instance
     */
    public void manageSaving(RobotController rc) throws GameActionException {
        // P3.2: QUOTA-BASED FORCED SAVING (HIGHEST PRIORITY - OVERRIDES MACRO-SAVING)
        if (isQuotaSavingNeeded(rc)) {
            enableSaving(rc);
        }
        
        // MACRO-SAVING CHECK (SECONDARY PRIORITY - EVALUATES EVEN IF QUOTA SAVING IS ACTIVE)
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        
        if (currentChips >= 1400 && currentPaint >= 300) {
            disableSaving(rc);
        } else if (currentChips < 1400 || currentPaint < 300) {
            enableSaving(rc);
        }
    }

    /**
     * Check paint saving mechanism and determine if production should continue.
     * @param rc RobotController instance
     * @return true if production should continue, false if should exit early to accumulate paint
     */
    public boolean checkPaintSaving(RobotController rc) throws GameActionException {
        // ============================================================================================
        // P2: PAINT SAVING MECHANISM
        // ============================================================================================
        // Pause production if paint < 300 (Splasher requirement)
        // Exception: Allow Mopper production ONLY if paint >= 100 AND Mopper quota unmet AND Splasher quota is met
        // Block Mopper production when Splasher quota unmet to force paint saving for high-priority units
        int currentPaint = rc.getPaint();
        if (currentPaint < 300) {
            int splasherQuota = quotaManager.calculateSplasherQuota(rc);
            int globalSplasherCount = quotaManager.getCurrentSplasherCount(rc);
            boolean splasherQuotaMet = globalSplasherCount >= splasherQuota;
            
            // Check Mopper quota - only allow Mopper production if Splasher quota is met OR emergency case
            int globalMopperCount = quotaManager.getGlobalMopperCount(rc);
            if (currentPaint >= 100 && globalMopperCount < MOPPER_UTILITY_QUOTA && splasherQuotaMet) {
                // Allow Mopper production (will be handled in quota-based production below)
                return true;
            } else {
                return false; // Exit early, accumulate paint
            }
        }
        return true;
    }
}

