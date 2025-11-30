package robotplayer.common;

/**
 * Shared constants for tower upgrade costs and thresholds.
 * These constants are used by all tower types (Paint, Money, Defense) to ensure
 * consistency and maintainability.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class TowerUpgradeConstants {
    
    /**
     * Chip cost to upgrade from Level 1 to Level 2.
     * Applies to all tower types (Paint, Money, Defense).
     */
    public static final int UPGRADE_L1_TO_L2_COST = 2500;
    
    /**
     * Chip cost to upgrade from Level 2 to Level 3.
     * Applies to all tower types (Paint, Money, Defense).
     */
    public static final int UPGRADE_L2_TO_L3_COST = 5000;
    
    /**
     * Safety buffer of chips to maintain after upgrade.
     * Prevents resource exhaustion and ensures minimum liquidity for robot spawning.
     * This value may be specialized per tower type if needed.
     */
    public static final int SAFETY_BUFFER = 500;
    
    /**
     * High threshold for autonomous upgrade override.
     * Towers with chips >= this threshold can upgrade regardless of saving state.
     * This value may be specialized per tower type if needed.
     */
    public static final int AUTONOMOUS_UPGRADE_THRESHOLD = 10000;
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private TowerUpgradeConstants() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

