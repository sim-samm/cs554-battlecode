package robotplayer.soldier;

/**
 * Centralized constants for soldier functionality.
 * This class provides all shared constants used across soldier utility classes,
 * making future tuning of heuristics significantly easier.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierConstants {
    
    /**
     * Enemy detection radius squared for tower building priority.
     * Value of 20 represents the standard maximum vision radius for a robot.
     * Defense Tower attack range is radius squared 16, so 20 ensures detection
     * just before enemies are fully in range to attack the eventual tower.
     */
    public static final int ENEMY_DETECTION_RADIUS_SQUARED = 20;

    /**
     * Early game limit for tower count.
     * When total towers are below this limit, prioritize rapid economic growth
     * by building Money/Paint towers based on current counts.
     */
    public static final int EARLY_GAME_LIMIT = 4;

    /**
     * Defense Tower percentage denominator.
     * Ensures at least 1/5 (20%) of towers are Defense Towers for perimeter defense.
     */
    public static final int DEFENSE_TOWER_PERCENTAGE_DENOMINATOR = 5;

    /**
     * Message value base for Money Tower count updates.
     * Messages with values 6000-6999 contain Money Tower count updates.
     */
    public static final int MONEY_TOWER_MESSAGE_BASE = 6000;

    /**
     * Message value base for Paint Tower count updates.
     * Messages with values 7000-7999 contain Paint Tower count updates.
     */
    public static final int PAINT_TOWER_MESSAGE_BASE = 7000;

    /**
     * Message value base for Defense Tower count updates.
     * Messages with values 8000-8999 contain Defense Tower count updates.
     */
    public static final int DEFENSE_TOWER_MESSAGE_BASE = 8000;

    /**
     * Message value range for each tower type category.
     * Each tower type uses a range of 1000 message values.
     */
    public static final int MESSAGE_VALUE_RANGE = 1000;

    /**
     * Tower category constant for Money towers.
     */
    public static final String TOWER_CATEGORY_MONEY = "MONEY";

    /**
     * Tower category constant for Paint towers.
     */
    public static final String TOWER_CATEGORY_PAINT = "PAINT";

    /**
     * Tower category constant for Defense towers.
     */
    public static final String TOWER_CATEGORY_DEFENSE = "DEFENSE";

    /**
     * Tower category constant for unknown tower types.
     */
    public static final String TOWER_CATEGORY_UNKNOWN = "UNKNOWN";

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierConstants() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

