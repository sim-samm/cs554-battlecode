package robotplayer;

import battlecode.common.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Factory for creating and caching unit handlers.
 * 
 * This factory implements a cached instance pattern to ensure that the same handler
 * instance is returned for the same robot across multiple turns. This is critical
 * because handlers manage instance state (e.g., knownAlliedTowerLocations in SoldierHandler).
 * Creating new instances each turn would lose this persistent state.
 */
public class UnitHandlerFactory {
    
    /**
     * Cache of handler instances keyed by robot ID.
     * This ensures each robot gets the same handler instance across turns,
     * preserving instance state like known tower locations.
     */
    private static final Map<Integer, UnitHandler> handlerCache = new HashMap<>();
    
    /**
     * Creates or retrieves a cached unit handler for the given robot.
     * 
     * The factory uses a cached instance pattern:
     * - First call for a robot ID creates a new handler and caches it
     * - Subsequent calls for the same robot ID return the cached instance
     * 
     * This is required because handlers manage instance state that must persist
     * across turns (e.g., SoldierHandler.knownAlliedTowerLocations).
     * 
     * @param rc The RobotController instance (used to get robot ID and type)
     * @return The appropriate UnitHandler for the robot type, or null if type not supported
     */
    public static UnitHandler create(RobotController rc) {
        int robotID = rc.getID();
        UnitType type = rc.getType();
        
        // Check if we already have a cached handler for this robot
        if (handlerCache.containsKey(robotID)) {
            return handlerCache.get(robotID);
        }
        
        // Create new handler based on unit type
        UnitHandler handler = null;
        switch (type) {
            case SOLDIER:
                handler = new SoldierHandler();
                break;
            case LEVEL_ONE_PAINT_TOWER:
            case LEVEL_TWO_PAINT_TOWER:
            case LEVEL_THREE_PAINT_TOWER:
                handler = new PaintTowerHandler();
                break;
            case LEVEL_ONE_MONEY_TOWER:
            case LEVEL_TWO_MONEY_TOWER:
            case LEVEL_THREE_MONEY_TOWER:
                handler = new MoneyTowerHandler();
                break;
            case LEVEL_ONE_DEFENSE_TOWER:
            case LEVEL_TWO_DEFENSE_TOWER:
            case LEVEL_THREE_DEFENSE_TOWER:
                handler = new DefenseTowerHandler();
                break;
            // Other unit types will be added in future refactoring steps
            default:
                // Return null for unsupported types
                // This allows RobotPlayer to handle unsupported types gracefully
                return null;
        }
        
        // Cache the handler for future turns
        if (handler != null) {
            handlerCache.put(robotID, handler);
        }
        
        return handler;
    }
}

