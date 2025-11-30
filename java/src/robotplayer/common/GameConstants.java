package robotplayer.common;

/**
 * General game constants shared across all unit types.
 * Contains message protocol definitions, tower categories, and other universal constants.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class GameConstants {
    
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
     * Defense Tower attack range squared.
     * Defense towers have an attack range of 4 units, so range squared is 16.
     * 
     * Note: If UnitType provides actionRadiusSquared in future Battlecode versions,
     * this constant should be replaced with dynamic access via UnitType.
     */
    public static final int DEFENSE_TOWER_ATTACK_RANGE_SQUARED = 16;

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private GameConstants() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

