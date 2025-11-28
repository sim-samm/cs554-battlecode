package robotplayer.tower;

/**
 * Centralized constants for tower message protocol.
 * All message values and ranges are defined here to prevent magic numbers
 * and ensure protocol consistency across the codebase.
 */
public final class MessageConstants {
    
    // Control message values
    public static final int SAVE_CHIPS = 1111;
    public static final int STOP_SAVING = 2222;
    public static final int TOWER_BUILT = 3333;
    
    // Splasher count message range
    public static final int SPLASHER_BASE = 4000;
    public static final int SPLASHER_MIN = 4000;
    public static final int SPLASHER_MAX = 5000;
    
    // Mopper count message range
    public static final int MOPPER_BASE = 5000;
    public static final int MOPPER_MIN = 5000;
    public static final int MOPPER_MAX = 6000;
    
    // Money Tower count message range
    public static final int MONEY_TOWER_BASE = 6000;
    public static final int MONEY_TOWER_MIN = 6000;
    public static final int MONEY_TOWER_MAX = 7000;
    
    // Paint Tower count message range
    public static final int PAINT_TOWER_BASE = 7000;
    public static final int PAINT_TOWER_MIN = 7000;
    public static final int PAINT_TOWER_MAX = 8000;
    
    // Defense Tower count message range
    public static final int DEFENSE_TOWER_BASE = 8000;
    public static final int DEFENSE_TOWER_MIN = 8000;
    public static final int DEFENSE_TOWER_MAX = 9000;
    
    // Spawn counter message range
    public static final int SPAWN_COUNTER_MIN = 0;
    public static final int SPAWN_COUNTER_MAX = 1000;
    
    // Count update message range (combined)
    public static final int COUNT_UPDATE_MIN = 4000;
    public static final int COUNT_UPDATE_MAX = 9000;
    
    // Private constructor to prevent instantiation
    private MessageConstants() {
        throw new AssertionError("MessageConstants should not be instantiated");
    }
}

