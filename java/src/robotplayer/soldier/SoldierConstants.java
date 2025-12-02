package robotplayer.soldier;

import robotplayer.common.GameConstants;

/**
 * Soldier-specific constants for strategic decision-making.
 * Contains soldier-specific heuristics and thresholds used for tower building
 * and tactical decisions.
 * 
 * General game constants (message bases, tower categories) are in GameConstants.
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
     * Delegates to GameConstants for consistency.
     */
    public static final int MONEY_TOWER_MESSAGE_BASE = GameConstants.MONEY_TOWER_MESSAGE_BASE;

    /**
     * Message value base for Paint Tower count updates.
     * Delegates to GameConstants for consistency.
     */
    public static final int PAINT_TOWER_MESSAGE_BASE = GameConstants.PAINT_TOWER_MESSAGE_BASE;

    /**
     * Message value base for Defense Tower count updates.
     * Delegates to GameConstants for consistency.
     */
    public static final int DEFENSE_TOWER_MESSAGE_BASE = GameConstants.DEFENSE_TOWER_MESSAGE_BASE;

    /**
     * Message value range for each tower type category.
     * Delegates to GameConstants for consistency.
     */
    public static final int MESSAGE_VALUE_RANGE = GameConstants.MESSAGE_VALUE_RANGE;

    /**
     * Tower category constant for Money towers.
     * Delegates to GameConstants for consistency.
     */
    public static final String TOWER_CATEGORY_MONEY = GameConstants.TOWER_CATEGORY_MONEY;

    /**
     * Tower category constant for Paint towers.
     * Delegates to GameConstants for consistency.
     */
    public static final String TOWER_CATEGORY_PAINT = GameConstants.TOWER_CATEGORY_PAINT;

    /**
     * Tower category constant for Defense towers.
     * Delegates to GameConstants for consistency.
     */
    public static final String TOWER_CATEGORY_DEFENSE = GameConstants.TOWER_CATEGORY_DEFENSE;

    /**
     * Tower category constant for unknown tower types.
     * Delegates to GameConstants for consistency.
     */
    public static final String TOWER_CATEGORY_UNKNOWN = GameConstants.TOWER_CATEGORY_UNKNOWN;
    
    /**
     * Threshold for detecting disrupted patterns (turns without painting).
     * If no painting occurs for more than this number of turns, the pattern is considered disrupted.
     */
    public static final int DISRUPTED_PATTERN_THRESHOLD = 3;
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierConstants() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

