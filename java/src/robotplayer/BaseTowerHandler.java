package robotplayer;

import battlecode.common.*;
import robotplayer.common.TowerUpgradeConstants;
import robotplayer.tower.*;

/**
 * Abstract base class for all tower handlers.
 * Provides common functionality shared across all tower types (Paint, Money, Defense).
 * 
 * This class extends BaseUnitHandler and implements the UnitHandler interface,
 * providing a foundation for polymorphic tower behavior in the Battlecode game.
 */
public abstract class BaseTowerHandler extends BaseUnitHandler {
    
    /**
     * High production threshold for autonomous production override.
     * Towers with chips >= this threshold can produce regardless of global savingChips flag.
     * Set significantly above the 1400 savings target to ensure only towers with massive surpluses override.
     */
    private static final int HIGH_PRODUCTION_THRESHOLD = 5000;
    
    protected final TowerMessageHandler messageHandler;
    protected final TowerSavingManager savingManager;
    protected final TowerProductionManager productionManager;
    protected final TowerSpawnCoordinator spawnCoordinator;
    protected final TowerQuotaManager quotaManager;
    protected final TowerIndicatorBuilder indicatorBuilder;
    
    /**
     * Each tower tracks its saving state as an instance variable.
     * This is tower-specific state that doesn't need team-wide synchronization.
     */
    protected int savingTurns = 0;
    
    /**
     * Constructor initializes all component managers.
     */
    protected BaseTowerHandler() {
        super();
        // Initialize components in dependency order
        this.quotaManager = new TowerQuotaManager();
        this.messageHandler = new TowerMessageHandler(quotaManager);
        this.savingManager = new TowerSavingManager(quotaManager);
        this.productionManager = new TowerProductionManager(quotaManager);
        this.spawnCoordinator = new TowerSpawnCoordinator();
        this.indicatorBuilder = new TowerIndicatorBuilder(quotaManager);
    }
    
    /**
     * Runs a single turn for a tower.
     * This method orchestrates the common tower lifecycle:
     * 1. Message processing
     * 2. Periodic broadcasting
     * 3. Saving management
     * 4. Spawn index calculation
     * 5. Unit production (if not saving)
     * 6. Indicator building
     * 7. Tower-specific logic (delegated to subclasses)
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If a game action fails
     */
    @Override
    public void run(RobotController rc) throws GameActionException {
        int towerID = rc.getID();
        MapLocation towerLoc = rc.getLocation();
        int roundNum = rc.getRoundNum();
        
        // Phase 1: Message Processing
        messageHandler.handleNewTowerBroadcast(rc, towerID, roundNum);
        Message[] messages = rc.readMessages(-1);
        int maxCounterFromMessages = messageHandler.processMessages(rc, messages, towerID, roundNum);
        
        // Phase 2: Saving Management (before periodic broadcasts to prioritize control messages)
        savingManager.manageSaving(rc);
        
        // Phase 3: Broadcasting (periodic) - deferred after saving management
        // Only broadcast if we're not in a critical saving state that needs control messages
        // This helps prevent message congestion that blocks STOP_SAVING broadcasts
        if (roundNum % 10 == 0) {
            // Attempt periodic broadcasts, but they're lower priority than control messages
            // If they fail due to message limits, that's acceptable
            try {
                messageHandler.broadcastSplasherCount(rc, towerID, roundNum);
            } catch (GameActionException e) {
                // Non-critical, skip if message limit reached
            }
            try {
                messageHandler.broadcastMopperCount(rc, towerID, roundNum);
            } catch (GameActionException e) {
                // Non-critical, skip if message limit reached
            }
            try {
                messageHandler.broadcastTowerCounts(rc, towerID, roundNum);
            } catch (GameActionException e) {
                // Non-critical, skip if message limit reached
            }
        }
        
        // Calculate spawn index (updates globalSpawnCounter)
        spawnCoordinator.calculateSpawnIndex(rc, maxCounterFromMessages, towerLoc, roundNum);
        
        // Phase 4: Production
        if (shouldProduceUnits(rc)) {
            if (!savingManager.checkPaintSaving(rc)) {
                // Early exit for paint saving
                String indicator = indicatorBuilder.buildIndicator(rc);
                rc.setIndicatorString(indicator);
                runTowerSpecificLogic(rc);
                return;
            }
            productionManager.attemptProduction(rc, towerID, roundNum);
        }
        
        // Phase 5: Finalization
        String indicator = indicatorBuilder.buildIndicator(rc);
        rc.setIndicatorString(indicator);
        runTowerSpecificLogic(rc);
    }
    
    /**
     * Determine if units should be produced based on multiple escape mechanisms.
     * Combines global flag, local threshold override, timeout check, and local resource check.
     * 
     * @param rc The RobotController instance
     * @return true if production should proceed, false if blocked
     * @throws GameActionException If a game action fails
     */
    private boolean shouldProduceUnits(RobotController rc) throws GameActionException {
        // Escape mechanism 1: Global savingChips flag is false (normal case)
        if (!RobotPlayer.savingChips) {
            return true;
        }
        
        // Escape mechanism 2: Local chip threshold override (high surplus)
        int currentChips = rc.getChips();
        if (currentChips >= HIGH_PRODUCTION_THRESHOLD) {
            return true;
        }
        
        // Escape mechanism 3: Saving timeout expired
        if (savingManager.isSavingTimeoutExpired(rc)) {
            return true;
        }
        
        // Escape mechanism 4: Local resources sufficient (autonomous decision)
        if (savingManager.shouldProduceBasedOnLocalResources(rc)) {
            return true;
        }
        
        // All escape mechanisms failed, respect global saving flag
        return false;
    }
    
    /**
     * Abstract method for tower-specific logic.
     * Subclasses must implement this to handle tower-specific behavior
     * (e.g., Paint Tower upgrades, Defense Tower attacks).
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If a game action fails
     */
    protected abstract void runTowerSpecificLogic(RobotController rc) throws GameActionException;
    
    /**
     * Determine if tower should respect the global saving state for upgrade decisions.
     * Towers with chips >= upgrade threshold can upgrade autonomously.
     * Towers with chips >= AUTONOMOUS_UPGRADE_THRESHOLD ignore saving state completely.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return true if should respect saving state, false if can upgrade autonomously
     */
    protected boolean shouldRespectSavingState(RobotController rc, int level) {
        int currentChips = rc.getChips();
        
        // High threshold override: towers with massive surpluses ignore saving completely
        if (currentChips >= TowerUpgradeConstants.AUTONOMOUS_UPGRADE_THRESHOLD) {
            return false;
        }
        
        // If tower has chips >= upgrade threshold, allow autonomous upgrade
        int requiredChips = getRequiredChipsForUpgrade(level);
        if (requiredChips > 0 && currentChips >= requiredChips) {
            return false; // Can afford upgrade, ignore saving state
        }
        
        // Otherwise, respect saving state
        return true;
    }
    
    /**
     * Get the chip cost required to upgrade from the current level to the next level.
     * @param currentLevel Current tower level (1, 2, or 3)
     * @return Chip cost for upgrade, or 0 if already at max level
     */
    protected int getUpgradeCost(int currentLevel) {
        switch (currentLevel) {
            case 1:
                return TowerUpgradeConstants.UPGRADE_L1_TO_L2_COST;
            case 2:
                return TowerUpgradeConstants.UPGRADE_L2_TO_L3_COST;
            case 3:
                return 0; // Already at max level
            default:
                return 0;
        }
    }
    
    /**
     * Get the total chips required (cost + safety buffer) to upgrade from current level.
     * @param currentLevel Current tower level (1, 2, or 3)
     * @return Total chips required (cost + buffer), or 0 if already at max level
     */
    protected int getRequiredChipsForUpgrade(int currentLevel) {
        int upgradeCost = getUpgradeCost(currentLevel);
        return upgradeCost > 0 ? upgradeCost + TowerUpgradeConstants.SAFETY_BUFFER : 0;
    }
    
    /**
     * Check if tower can afford the upgrade with safety buffer.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return true if can afford upgrade with safety buffer
     */
    protected boolean canAffordUpgrade(RobotController rc, int level) {
        int requiredChips = getRequiredChipsForUpgrade(level);
        if (requiredChips == 0) {
            return false; // Already at max level
        }
        return rc.getChips() >= requiredChips;
    }
    
    /**
     * Broadcast tower upgrade event (TOWER_BUILT message).
     * @param rc RobotController instance
     */
    protected void broadcastTowerUpgrade(RobotController rc) {
        try {
            rc.broadcastMessage(3333);
        } catch (Exception ignored) {
            // best-effort
        }
    }
    
    /**
     * Builds the upgrade status indicator string with chip information, upgrade status, and saving state.
     * This centralizes the complex conditional logic to reduce cyclomatic complexity in specialized handlers.
     * @param rc RobotController instance
     * @param level Current tower level
     * @return Complete upgrade status indicator string
     * @throws GameActionException If a game action fails
     */
    protected String buildUpgradeStatusIndicator(RobotController rc, int level) throws GameActionException {
        int currentChips = rc.getChips();
        int requiredChips = getRequiredChipsForUpgrade(level);
        boolean canAfford = canAffordUpgrade(rc, level);
        boolean respectSaving = shouldRespectSavingState(rc, level);
        
        StringBuilder status = new StringBuilder();
        
        // Add chip information
        status.append(" | Chips: ").append(currentChips);
        if (level < 3) {
            status.append("/").append(requiredChips);
        }
        
        // Add upgrade status (complex logic extracted to separate method)
        status.append(buildUpgradeStatusText(level, canAfford, respectSaving, requiredChips, currentChips));
        
        // Add saving state if active and relevant
        if (savingTurns > 0 && respectSaving) {
            status.append(" | Saving ").append(savingTurns).append(" turns");
        }
        
        return status.toString();
    }
    
    /**
     * Builds the upgrade status text based on level, affordability, and saving state.
     * This method extracts the complex conditional logic to reduce cyclomatic complexity.
     * @param level Current tower level
     * @param canAfford Whether tower can afford the upgrade
     * @param respectSaving Whether tower should respect saving state
     * @param requiredChips Total chips required for upgrade
     * @param currentChips Current chips available
     * @return Upgrade status text string
     */
    private String buildUpgradeStatusText(int level, boolean canAfford, boolean respectSaving, 
                                         int requiredChips, int currentChips) {
        if (level >= 3) {
            return " | Max level";
        }
        if (canAfford && !respectSaving) {
            return " | Ready to upgrade";
        }
        if (canAfford && respectSaving && savingTurns > 0) {
            return " | Ready (saving " + savingTurns + " turns)";
        }
        if (canAfford) {
            return " | Ready to upgrade";
        }
        int needed = requiredChips - currentChips;
        return " | Need " + needed + " more chips";
    }
}

