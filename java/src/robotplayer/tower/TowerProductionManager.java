package robotplayer.tower;

import battlecode.common.*;
import robotplayer.BaseUnitHandler;
import robotplayer.RobotPlayer;

/**
 * Manages unit production for towers.
 */
public class TowerProductionManager {
    
    private static final int SOLDIER_UTILITY_QUOTA = 2;
    private static final int MOPPER_UTILITY_QUOTA = 2;
    
    private final TowerQuotaManager quotaManager;
    
    public TowerProductionManager(TowerQuotaManager quotaManager) {
        this.quotaManager = quotaManager;
    }
    
    /**
     * Attempt unit production in priority order.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param roundNum Current round number
     * @return true if a unit was built
     */
    public boolean attemptProduction(RobotController rc, int towerID, int roundNum) throws GameActionException {
        int currentChips = rc.getChips();
        int currentPaint = rc.getPaint();
        
        if (attemptSplasherProduction(rc, towerID, currentChips, currentPaint)) {
            return true;
        }
        if (attemptSoldierProduction(rc, towerID, currentChips, currentPaint, roundNum)) {
            return true;
        }
        return attemptMopperProduction(rc, towerID, currentChips, currentPaint);
    }
    
    /**
     * Attempt to build a Splasher if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if a Splasher was built, false otherwise
     */
    public boolean attemptSplasherProduction(RobotController rc, int towerID, int currentChips, int currentPaint) throws GameActionException {
        // Priority 1: Splasher (if quota unmet AND chips >= 400 AND paint >= 300) - HIGHEST PRIORITY
        if (currentChips >= 400 && currentPaint >= 300) {
            int splasherQuota = quotaManager.calculateSplasherQuota(rc);
            int globalSplasherCount = quotaManager.getCurrentSplasherCount(rc);
            
            if (globalSplasherCount < splasherQuota) {
                System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SPLASHER (quota unmet: " + globalSplasherCount + " < " + splasherQuota + ")");
                return tryBuildUnit(rc, towerID, UnitType.SPLASHER, "SPLASHER", currentChips, currentPaint, false);
            }
        }
        return false;
    }

    /**
     * Check if resources are sufficient for Soldier production.
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if resources are sufficient
     */
    private boolean checkSoldierResources(int currentChips, int currentPaint) {
        return currentChips >= 250 && currentPaint >= 200;
    }
    
    /**
     * Check if Soldier quota is unmet.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @return true if quota is unmet
     */
    private boolean checkSoldierQuota(RobotController rc, int towerID) throws GameActionException {
        int globalSoldierCount = quotaManager.getGlobalSoldierCount(rc);
        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check PASSED | globalSoldierCount=" + globalSoldierCount + " | quota=" + SOLDIER_UTILITY_QUOTA);
        return globalSoldierCount < SOLDIER_UTILITY_QUOTA;
    }
    
    /**
     * Build Soldier if eligible (resources and quota checks passed).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @param globalSoldierCount Current global Soldier count
     * @return true if Soldier was built
     */
    private boolean buildSoldierIfEligible(RobotController rc, int towerID, int currentChips, int currentPaint, int globalSoldierCount) throws GameActionException {
        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check PASSED | globalSoldierCount=" + globalSoldierCount + " < quota=" + SOLDIER_UTILITY_QUOTA);
        System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build SOLDIER (P4.1 quota unmet: " + globalSoldierCount + " < " + SOLDIER_UTILITY_QUOTA + ")");
        return tryBuildUnit(rc, towerID, UnitType.SOLDIER, "SOLDIER", currentChips, currentPaint, true);
    }
    
    /**
     * Attempt to build a Soldier if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @param roundNum Current round number
     * @return true if a Soldier was built, false otherwise
     */
    public boolean attemptSoldierProduction(RobotController rc, int towerID, int currentChips, int currentPaint, int roundNum) throws GameActionException {
        // Priority 2: Soldier production (P4.1 SOLDIER QUOTA SYSTEM - runs BEFORE Mopper)
        System.out.println("[SPAWN_DIAG] Tower #" + towerID + " @ Round " + roundNum + " checking Soldier production (P4.1) | chips=" + currentChips + " (need >=250) | paint=" + currentPaint + " (need >=200)");
        
        if (!checkSoldierResources(currentChips, currentPaint)) {
            if (currentChips < 250) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | chips=" + currentChips + " < 250 | BLOCKING production");
            } else if (currentPaint < 200) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): resource check FAILED | paint=" + currentPaint + " < 200 | BLOCKING production");
            }
            return false;
        }
        
        if (!checkSoldierQuota(rc, towerID)) {
            int globalSoldierCount = quotaManager.getGlobalSoldierCount(rc);
            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " Soldier production (P4.1): quota check FAILED | globalSoldierCount=" + globalSoldierCount + " >= quota=" + SOLDIER_UTILITY_QUOTA + " | BLOCKING production");
            return false;
        }
        
        int globalSoldierCount = quotaManager.getGlobalSoldierCount(rc);
        return buildSoldierIfEligible(rc, towerID, currentChips, currentPaint, globalSoldierCount);
    }

    /**
     * Check Mopper production prerequisites (resources and Splasher quota).
     * @param rc RobotController instance
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if prerequisites are met
     */
    private boolean checkMopperPrerequisites(RobotController rc, int currentChips, int currentPaint) throws GameActionException {
        if (currentChips < 300 || currentPaint < 100) {
            return false;
        }
        int splasherQuota = quotaManager.calculateSplasherQuota(rc);
        int globalSplasherCount = quotaManager.getCurrentSplasherCount(rc);
        return globalSplasherCount >= splasherQuota;
    }
    
    /**
     * Build Mopper if eligible (prerequisites and quota checks passed).
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @param globalMopperCount Current global Mopper count
     * @return true if Mopper was built
     */
    private boolean buildMopperIfEligible(RobotController rc, int towerID, int currentChips, int currentPaint, int globalMopperCount) throws GameActionException {
        System.out.println("[QUOTA_PRODUCTION] Tower #" + towerID + " attempting to build MOPPER (quota unmet: " + globalMopperCount + " < " + MOPPER_UTILITY_QUOTA + ", Splasher quota met)");
        return tryBuildUnit(rc, towerID, UnitType.MOPPER, "MOPPER", currentChips, currentPaint, false);
    }
    
    /**
     * Attempt to build a Mopper if quota is unmet and resources are available.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param currentChips Current chip count
     * @param currentPaint Current paint count
     * @return true if a Mopper was built, false otherwise
     */
    public boolean attemptMopperProduction(RobotController rc, int towerID, int currentChips, int currentPaint) throws GameActionException {
        // Priority 3: Mopper production (only if neither Splasher nor Soldier were built AND quota unmet AND Splasher quota is met)
        if (!checkMopperPrerequisites(rc, currentChips, currentPaint)) {
            return false;
        }
        
        int globalMopperCount = quotaManager.getGlobalMopperCount(rc);
        if (globalMopperCount >= MOPPER_UTILITY_QUOTA) {
            return false;
        }
        
        return buildMopperIfEligible(rc, towerID, currentChips, currentPaint, globalMopperCount);
    }

    /**
     * Generic method to attempt building a unit at a valid location.
     * Tries all directions until a valid build location is found.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitType UnitType to build
     * @param unitTypeName Name of unit type for logging
     * @param currentChips Current chip count for logging
     * @param currentPaint Current paint count for logging
     * @param enableDiagnostics Whether to enable detailed diagnostic logging (for Soldier)
     * @return true if unit was built successfully, false otherwise
     */
    public boolean tryBuildUnit(RobotController rc, int towerID, UnitType unitType, String unitTypeName, 
                                        int currentChips, int currentPaint, boolean enableDiagnostics) throws GameActionException {
        int buildAttempts = 0;
        for (int i = 0; i < BaseUnitHandler.directions.length; i++) {
            Direction dir = BaseUnitHandler.directions[(RobotPlayer.rng.nextInt(BaseUnitHandler.directions.length) + i) % BaseUnitHandler.directions.length];
            MapLocation nextLoc = rc.getLocation().add(dir);
            buildAttempts++;
            
            if (attemptBuildAtLocation(rc, towerID, unitType, unitTypeName, nextLoc, buildAttempts, currentChips, currentPaint, enableDiagnostics)) {
                return true;
            }
        }
        
        System.out.println("[QUOTA_PRODUCTION] ✗ Failed to build " + unitTypeName + " (no valid location)");
        if (enableDiagnostics) {
            System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✗ FAILED to build " + unitTypeName + " after " + buildAttempts + " attempts - no valid location found");
        }
        return false;
    }

    /**
     * Attempt to build a unit at a specific location.
     * Handles validation, building, and exception handling for a single location.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitType UnitType to build
     * @param unitTypeName Name of unit type for logging
     * @param nextLoc Location to attempt building at
     * @param buildAttempts Current attempt number for logging
     * @param currentChips Current chip count for logging
     * @param currentPaint Current paint count for logging
     * @param enableDiagnostics Whether to enable detailed diagnostic logging
     * @return true if unit was built successfully, false otherwise
     */
    public boolean attemptBuildAtLocation(RobotController rc, int towerID, UnitType unitType, String unitTypeName,
                                                  MapLocation nextLoc, int buildAttempts, int currentChips, int currentPaint,
                                                  boolean enableDiagnostics) throws GameActionException {
        if (!rc.onTheMap(nextLoc)) {
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " " + unitTypeName + " build attempt #" + buildAttempts + ": location " + nextLoc + " is off map");
            }
            return false;
        }
        
        if (!rc.canBuildRobot(unitType, nextLoc)) {
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " " + unitTypeName + " build attempt #" + buildAttempts + ": location " + nextLoc + " | canBuildRobot=false");
            }
            return false;
        }
        
        // Defensive resource check: re-check resources immediately before buildRobot()
        int chipsBeforeBuild = rc.getChips();
        int paintBeforeBuild = rc.getPaint();
        if (enableDiagnostics) {
            System.out.println("[DEFENSIVE_CHECK] Tower #" + towerID + " re-checking resources before " + unitTypeName + " build | chips=" + chipsBeforeBuild + " | paint=" + paintBeforeBuild);
        }
        
        try {
            rc.buildRobot(unitType, nextLoc);
            System.out.println("[QUOTA_PRODUCTION] ✓ BUILT A " + unitTypeName + " at " + nextLoc + " (quota-based production, chips: " + currentChips + ", paint: " + currentPaint + ")");
            if (enableDiagnostics) {
                System.out.println("[SPAWN_DIAG] Tower #" + towerID + " ✓ SUCCESSFULLY BUILT " + unitTypeName + " at " + nextLoc + " after " + buildAttempts + " attempts");
            }
            
            updateSpawnCounter(rc, towerID, unitTypeName);
            return true;
        } catch (GameActionException e) {
            handleBuildException(rc, towerID, unitTypeName, e);
            return false;
        }
    }

    /**
     * Update spawn counter and broadcast after successful unit build.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitTypeName Name of unit type for logging
     */
    public void updateSpawnCounter(RobotController rc, int towerID, String unitTypeName) {
        RobotPlayer.globalSpawnCounter++;
        try {
            int counterValue = RobotPlayer.globalSpawnCounter % 1000; // Ensure value is in range 0-999
            rc.broadcastMessage(counterValue);
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " broadcasted updated globalSpawnCounter: " + RobotPlayer.globalSpawnCounter + " (value: " + counterValue + ") after " + unitTypeName + " build");
        } catch (Exception e) {
            System.out.println("[SPAWN_INDEX] Tower #" + towerID + " failed to broadcast counter after " + unitTypeName + " build: " + e.getMessage());
        }
    }

    /**
     * Handle build exception with detailed logging.
     * @param rc RobotController instance
     * @param towerID ID of the tower
     * @param unitTypeName Name of unit type for logging
     * @param e The exception that occurred
     */
    public void handleBuildException(RobotController rc, int towerID, String unitTypeName, GameActionException e) {
        GameActionExceptionType exceptionType = e.getType();
        int bytecodeAfterException = Clock.getBytecodeNum();
        int bytecodeLimit = GameConstants.ROBOT_BYTECODE_LIMIT;
        System.out.println("[EXCEPTION] Tower #" + towerID + " buildRobot(" + unitTypeName + ") failed | exceptionType=" + exceptionType + " | bytecode=" + bytecodeAfterException + "/" + bytecodeLimit + " | penalty=500");
        System.out.println("[EXCEPTION] Tower #" + towerID + " NOT incrementing spawn counter due to exception");
    }
}

