package robotplayer.soldier;

import battlecode.common.*;

/**
 * Handles tower completion and painting logic for soldiers.
 * Monitors chip counts, completes tower patterns, and coordinates with messaging.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierTowerBuilder {

    /**
     * Monitors chip count after painting is complete and calls completeTowerPattern()
     * only when chips >= 1000 (construction requirement) and canCompleteTowerPattern() returns true.
     * After successful completion, sends TOWER_BUILT message (3333) to nearby towers using sendMessage(),
     * which will then rebroadcast it to all towers. This ensures continuous monitoring of chips until the threshold is met.
     * 
     * Message Cleanup Logic: After tower completion, checks chip state:
     * - If chips >= 1000: Sends TOWER_BUILT (skip SAVE_CHIPS)
     * - If chips < 1000: Sends SAVE_CHIPS (skip TOWER_BUILT)
     * This prevents conflicting signals in the same turn.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     */
    public static void monitorChipsAndCompleteTower(RobotController rc, MapLocation targetLoc) throws GameActionException {
        // First check if painting is complete
        if (!isPaintingComplete(rc, targetLoc)) {
            // Painting is not complete - don't check chips yet
            return;
        }
        
        // Painting is complete - check chip count
        int chips = rc.getChips();
        int soldierID = rc.getID();
        int roundNum = rc.getRoundNum();
        System.out.println("[SOLDIER #" + soldierID + " @ RND " + roundNum + "] CHECKING CHIPS: Current Chips: " + chips + ". Waiting for 1000 (construction requirement).");
        
        // Only complete tower if chips >= 1000 (construction requirement)
        if (chips >= 1000) {
            // Attempt to complete the tower
            UnitType builtTower = attemptTowerCompletion(rc, targetLoc, chips);
            
            if (builtTower != null) {
                // Tower was built - update counts and send appropriate message
                SoldierTowerCountManager.updateTowerCounts(rc, builtTower, soldierID);
                
                // Check chip state after completion and send appropriate message
                int chipsAfterCompletion = rc.getChips();
                determinePostCompletionMessage(rc, chipsAfterCompletion, soldierID, roundNum, targetLoc);
            } else {
                // Can't complete tower yet (e.g., action not ready)
                System.out.println("Painting complete, chips >= 1000, but cannot complete tower pattern yet");
                System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " painting complete, chips >= 1000, but cannot complete tower pattern yet (action not ready?)");
            }
        } else {
            // Painting complete but chips < 1000 - continue monitoring
            // Send SAVE_CHIPS signal to ensure towers continue saving chips
            System.out.println("Painting complete, but chips (" + chips + ") < 1000. Continuing to monitor...");
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " painting complete but chips < 1000 (" + chips + "), sending SAVE_CHIPS signal");
            SoldierMessaging.broadcastSaveChipsSignal(rc);
        }
    }

    /**
     * Checks if all pattern tiles have paint matching their marks.
     * Returns true only if all marked tiles (non-EMPTY marks) have matching paint.
     * Returns false if any marked tile has mismatched paint or no pattern is marked.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     * @return true if all marked tiles have matching paint, false otherwise
     */
    public static boolean isPaintingComplete(RobotController rc, MapLocation targetLoc) throws GameActionException {
        // Get all tiles in the pattern radius (8 tiles from targetLoc)
        MapInfo[] patternTiles = rc.senseNearbyMapInfos(targetLoc, 8);
        
        // Track if we found any marked tiles
        boolean foundMarkedTile = false;
        
        // Check each tile in the pattern
        for (MapInfo tile : patternTiles) {
            PaintType mark = tile.getMark();
            
            // Skip tiles with no mark (EMPTY)
            if (mark == PaintType.EMPTY) {
                continue;
            }
            
            // Found a marked tile
            foundMarkedTile = true;
            
            // Check if the paint matches the mark
            PaintType paint = tile.getPaint();
            if (mark != paint) {
                // Mismatch found - painting is incomplete
                return false;
            }
        }
        
        // If we found marked tiles and all matched, painting is complete
        // If no marked tiles were found, painting is not complete (no pattern marked)
        return foundMarkedTile;
    }

    /**
     * Helper function: attemptTowerCompletion
     * Attempts to complete a tower at the target location using strategic priority.
     * 
     * @param rc The RobotController instance
     * @param targetLoc The target location of the tower pattern
     * @param chips Current chip count (injected parameter)
     * @return UnitType of the tower that was built, or null if no tower was built
     */
    private static UnitType attemptTowerCompletion(RobotController rc, MapLocation targetLoc, int chips) throws GameActionException {
        if (chips < 1000) {
            return null; // Not enough chips
        }
        
        // Use strategic tower building priority: Defense (enemy threat) → Money/Paint (economy balance)
        UnitType priorityTower = SoldierTowerPriority.getTowerBuildingPriority(rc, targetLoc);
        
        // Only build the priority tower type - no fallback logic
        if (rc.canCompleteTowerPattern(priorityTower, targetLoc)) {
            rc.completeTowerPattern(priorityTower, targetLoc);
            
            if (priorityTower == UnitType.LEVEL_ONE_PAINT_TOWER) {
                rc.setTimelineMarker("Tower built", 0, 255, 0);
                System.out.println("Built a paint tower at " + targetLoc + "!");
            } else if (priorityTower == UnitType.LEVEL_ONE_MONEY_TOWER) {
                rc.setTimelineMarker("Tower built", 0, 255, 255);
                System.out.println("Built a money tower at " + targetLoc + "!");
            } else if (priorityTower == UnitType.LEVEL_ONE_DEFENSE_TOWER) {
                rc.setTimelineMarker("Tower built", 255, 255, 0);
                System.out.println("Built a defense tower at " + targetLoc + "!");
            }
            
            return priorityTower;
        }
        
        return null; // Could not complete tower
    }

    /**
     * Helper function: determinePostCompletionMessage
     * Determines and sends the appropriate message after tower completion based on chip state.
     * 
     * @param rc The RobotController instance
     * @param chipsAfterCompletion Chip count after tower completion (injected parameter)
     * @param soldierID The ID of the soldier for logging
     * @param roundNum The current round number for logging
     * @param targetLoc The target location where the tower was built
     */
    private static void determinePostCompletionMessage(RobotController rc, int chipsAfterCompletion, int soldierID, int roundNum, MapLocation targetLoc) throws GameActionException {
        System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " completed tower at " + targetLoc + " - chips after completion: " + chipsAfterCompletion);
        System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " @ Round " + roundNum + " ✓ TOWER COMPLETED at " + targetLoc + " | chips after completion: " + chipsAfterCompletion);
        
        if (chipsAfterCompletion >= 1000) {
            // Chips still >= 1000 after completion - send TOWER_BUILT (skip SAVE_CHIPS)
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " chips >= 1000 (" + chipsAfterCompletion + "), sending TOWER_BUILT signal");
            SoldierMessaging.broadcastTowerBuiltSignal(rc);
        } else {
            // Chips dropped below 1000 after completion - send SAVE_CHIPS (skip TOWER_BUILT)
            System.out.println("[TOWER_BUILT] Soldier #" + soldierID + " chips dropped below 1000 after completion - sending SAVE_CHIPS instead");
            System.out.println("[TOWER_BUILT_FLOW] Soldier #" + soldierID + " chips < 1000 (" + chipsAfterCompletion + "), sending SAVE_CHIPS instead of TOWER_BUILT");
            SoldierMessaging.broadcastSaveChipsSignal(rc);
        }
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierTowerBuilder() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

