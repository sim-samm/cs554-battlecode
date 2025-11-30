package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Manages tower saving state based on quota and macro-saving logic.
 */
public class TowerSavingManager {
    
    private static final int MOPPER_UTILITY_QUOTA = 2;
    
    /**
     * Maximum number of turns to remain in saving mode before timeout forces production.
     * Prevents infinite saving loops when coordination messages fail.
     */
    private static final int MAX_SAVE_TURNS = 50;
    
    /**
     * Round number when saving was last initiated.
     * Used to track timeout for saving mode.
     */
    private static int startSaveRound = -1;
    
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
     * Records the round when saving starts for timeout tracking.
     * @param rc RobotController instance
     */
    public void enableSaving(RobotController rc) {
        if (!RobotPlayer.savingChips) {
            RobotPlayer.savingChips = true;
            startSaveRound = rc.getRoundNum();
            try {
                rc.broadcastMessage(1111);
            } catch (Exception e) {
                // Silent fail - message propagation is best-effort
            }
        }
    }

    /**
     * Disable saving and broadcast STOP_SAVING message.
     * Resets the saving timeout tracker.
     * @param rc RobotController instance
     */
    public void disableSaving(RobotController rc) {
        if (RobotPlayer.savingChips) {
            RobotPlayer.savingChips = false;
            startSaveRound = -1; // Reset timeout tracker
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
     * Checks timeout and forces disable if expired.
     * @param rc RobotController instance
     */
    public void manageSaving(RobotController rc) throws GameActionException {
        // Check timeout first - force disable if expired
        if (isSavingTimeoutExpired(rc)) {
            disableSaving(rc);
            return;
        }
        
        // P3.2: QUOTA-BASED FORCED SAVING (HIGHEST PRIORITY - OVERRIDES MACRO-SAVING)
        if (isQuotaSavingNeeded(rc)) {
            enableSaving(rc);
            return;
        }
        
        // MACRO-SAVING CHECK (SECONDARY PRIORITY - EVALUATES EVEN IF QUOTA SAVING IS ACTIVE)
        // Use local resource check as primary decision factor
        if (shouldProduceBasedOnLocalResources(rc)) {
            disableSaving(rc);
        } else {
            enableSaving(rc);
        }
    }
    
    /**
     * Check if saving timeout has expired.
     * @param rc RobotController instance
     * @return true if timeout expired, false otherwise
     */
    public boolean isSavingTimeoutExpired(RobotController rc) {
        if (startSaveRound < 0) {
            return false; // No saving in progress
        }
        int currentRound = rc.getRoundNum();
        return (currentRound > startSaveRound + MAX_SAVE_TURNS);
    }
    
    /**
     * Determine if production should proceed based on local tower resources.
     * Each tower makes autonomous decisions based on its own chips and paint.
     * @param rc RobotController instance
     * @return true if local resources are sufficient (chips >= 1400 AND paint >= 300)
     */
    public boolean shouldProduceBasedOnLocalResources(RobotController rc) {
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        return (currentChips >= 1400 && currentPaint >= 300);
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

