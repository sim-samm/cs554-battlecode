package robotplayer;

import battlecode.common.*;
import robotplayer.soldier.*;

import java.util.HashSet;
import java.util.Set;

/**
 * Handler for Soldier unit type.
 * Manages soldier behavior including tower building, enemy engagement, and strategic movement.
 * 
 * This class extends BaseUnitHandler and implements the UnitHandler interface,
 * providing polymorphic behavior for Soldier units in the Battlecode game.
 */
public class SoldierHandler extends BaseUnitHandler {
    
    /**
     * Known locations of allied towers.
     * This set persists across turns for each soldier, allowing it to remember
     * which ruin locations are occupied by allied towers, even if they're out of sensor range.
     * Note: This is instance state, not shared between robots.
     */
    private final Set<MapLocation> knownAlliedTowerLocations;
    
    /**
     * Constructor initializes the soldier's memory of known tower locations.
     */
    public SoldierHandler() {
        super();
        this.knownAlliedTowerLocations = new HashSet<>();
    }
    
    
    // Not sure this is the right spot for this with refactor, but for now just testing
    private int turnsWithoutPainting = 0;

    /**
     * Runs a single turn for a Soldier.
     * This method contains all the logic previously in RobotPlayer.runSoldier().
     * 
     * @param rc The RobotController instance
     * @throws GameActionException If a game action fails
     */
    @Override
    public void run(RobotController rc) throws GameActionException {
        // Read messages to update global tower counts
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            int msgValue = m.getBytes();
            
            // Check for Money Tower count updates (values 6000-6999)
            if (msgValue >= 6000 && msgValue < 7000) {
                int moneyTowerCountFromMessage = msgValue - 6000;
                if (moneyTowerCountFromMessage > RobotPlayer.getGlobalMoneyTowerCount()) {
                    RobotPlayer.setGlobalMoneyTowerCount(moneyTowerCountFromMessage);
                }
            }
            
            // Check for Paint Tower count updates (values 7000-7999)
            if (msgValue >= 7000 && msgValue < 8000) {
                int paintTowerCountFromMessage = msgValue - 7000;
                if (paintTowerCountFromMessage > RobotPlayer.getGlobalPaintTowerCount()) {
                    RobotPlayer.setGlobalPaintTowerCount(paintTowerCountFromMessage);
                }
            }
            
            // Check for Defense Tower count updates (values 8000-8999)
            if (msgValue >= 8000 && msgValue < 9000) {
                int defenseTowerCountFromMessage = msgValue - 8000;
                if (defenseTowerCountFromMessage > RobotPlayer.getGlobalDefenseTowerCount()) {
                    RobotPlayer.setGlobalDefenseTowerCount(defenseTowerCountFromMessage);
                }
            }
        }
        
        // Update memory of known allied towers by scanning nearby robots
        // This should be done first each turn to keep memory current
        SoldierTowerMemory.updateKnownAlliedTowers(rc, knownAlliedTowerLocations);
        
        // Find the closest visible ruin using distance squared comparison
        // Pass memory set to avoid re-checking known towers
        MapLocation targetLoc = SoldierRuinFinder.findClosestRuin(rc, knownAlliedTowerLocations);
        
        // Validate target location: check if it's occupied by an allied tower
        // This prevents soldiers from getting stuck targeting ruins that have been claimed
        if (targetLoc != null) {
            if (SoldierTowerMemory.isOccupiedByAlliedTower(rc, targetLoc)) {
                targetLoc = null; // Clear target to force transition to exploration/attack mode
            } else {
                // Send SAVE_CHIPS signal early when we start working on a pattern and chips < 1400
                // This ensures towers stop production early enough for chips to accumulate (buffer threshold)
                int currentChips = rc.getChips();
                if (currentChips < 1400) {
                    System.out.println("[SAVE_CHIPS] Soldier #" + rc.getID() + " found target ruin at " + targetLoc + " with chips " + currentChips + " < 1400 - sending SAVE_CHIPS signal");
                    SoldierMessaging.broadcastSaveChipsSignal(rc);
                }
            }
        }
        
        if (targetLoc != null) {
            // Use the closest ruin location as the target
            // Use smart movement to approach the ruin
            moveToObjective(rc, targetLoc);

            // Check again if target is still valid BEFORE marking/working on pattern
            // This prevents soldiers from continuing to work on ruins that were just claimed
            if (SoldierTowerMemory.isOccupiedByAlliedTower(rc, targetLoc)) {
                targetLoc = null; // Clear target to break out of construction logic
            } else {
                // Mark the pattern we need to draw to build a tower here if we haven't already.
                // CRITICAL FIX: Determine the strategic tower type BEFORE marking to ensure
                // the marked pattern matches the completion type. This prevents canCompleteTowerPattern()
                // from returning false due to type mismatch.
                MapLocation shouldBeMarked = targetLoc.subtract(rc.getLocation().directionTo(targetLoc));
                MapInfo markInfo = rc.senseMapInfo(shouldBeMarked);
                if (markInfo.getMark() == PaintType.EMPTY) {
                    try {
                        // Use strategic tower building priority to determine which tower type to build
                        UnitType priorityTowerType = SoldierTowerPriority.getTowerBuildingPriority(rc, targetLoc);
                        if (rc.canMarkTowerPattern(priorityTowerType, targetLoc)) {
                            rc.markTowerPattern(priorityTowerType, targetLoc);
                            System.out.println("[TOWER_MARKING] Soldier #" + rc.getID() + " marked " + priorityTowerType + " pattern at " + targetLoc);
                        }
                    } catch (GameActionException e) {
                        // If we can't determine priority or mark, continue - pattern might be marked by another soldier
                        System.out.println("[TOWER_MARKING] Soldier #" + rc.getID() + " could not mark pattern at " + targetLoc + ": " + e.getMessage());
                    }
                } else {
                    // Pattern already marked - continue with existing mark
                    // Note: We can't overwrite without removing mark first (which costs 25 paint).
                    // We rely on monitorChipsAndCompleteTower() to use the same priority logic
                    // (getTowerBuildingPriority()) which should prevent type mismatches between
                    // marking and completion, as both use the same strategic decision function.
                }
                
                // Check one more time before painting (pattern might have been marked earlier)
                if (!SoldierTowerMemory.isOccupiedByAlliedTower(rc, targetLoc)) {
                    // Send periodic SAVE_CHIPS signal while painting pattern is in progress and chips < 1400
                    // This ensures towers continue to save chips while we're working on the pattern (buffer threshold)
                    int currentChips = rc.getChips();
                    if (currentChips < 1400) {
                        System.out.println("[SAVE_CHIPS] Soldier #" + rc.getID() + " painting pattern at " + targetLoc + " with chips " + currentChips + " < 1400 - sending periodic SAVE_CHIPS signal");
                        SoldierMessaging.broadcastSaveChipsSignal(rc);
                    }

                    // Fill in any spots in the pattern with the appropriate paint.
		    boolean didPaint = false;
		    for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
    		        if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY) {
        	  	    boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
        		    if (rc.canAttack(patternTile.getMapLocation())) {
             			rc.attack(patternTile.getMapLocation(), useSecondaryColor);
            			didPaint = true;
        		     }
    			}
		    }
		    
		    // increment turnswithoutpainting if we ain't painting		
		    if (didPaint) {
    			turnsWithoutPainting = 0;
		    } else {
    			turnsWithoutPainting++;
		    }
			
		 

                    // Monitor chips and complete tower when painting is complete and chips >= 1000.
                    // This continuously polls rc.getChips() after painting is complete to know the precise
                    // moment the team has 1000 chips required for finalization.
                    SoldierTowerBuilder.monitorChipsAndCompleteTower(rc, targetLoc);


		    if (turnsWithoutPainting > SoldierConstants.DISRUPTED_PATTERN_THRESHOLD && !SoldierTowerBuilder.isPaintingComplete(rc, targetLoc)) {
		        // Clear existing marks
		        for (MapInfo tile : rc.senseNearbyMapInfos(targetLoc, 8)) {
		            MapLocation tileLoc = tile.getMapLocation();
		            if (tile.getMark() != PaintType.EMPTY && rc.canRemoveMark(tileLoc)) {
		                rc.removeMark(tileLoc);
		            }
		        }
		        // Remark as defense tower
		        UnitType defenseType = UnitType.LEVEL_ONE_DEFENSE_TOWER;
		        if (rc.canMarkTowerPattern(defenseType, targetLoc)) {
		            rc.markTowerPattern(defenseType, targetLoc);
		            System.out.println("[DISRUPTED] Soldier #" + rc.getID() + " remarked disrupted pattern at " + targetLoc + " as DEFENSE");
		        } else {
		            // Abandon if cannot remark
		            targetLoc = null;
		            System.out.println("[DISRUPTED] Soldier #" + rc.getID() + " abandoned disrupted pattern at " + targetLoc);
		        }
		        turnsWithoutPainting = 0;
		    }

                } else {
                    targetLoc = null;
                }
            }
        }
        
        // If targetLoc is null (either from start or cleared during checks), engage enemies
        if (targetLoc == null) {
            // If no ruin, prioritize enemy engagement or exploration
            attackNearestEnemy(rc);

            // Optionally, move toward a strategic location (e.g., center of map or rally point)
            // moveToObjective(rc, new MapLocation(10, 10));
        }
    }
}

