package robotplayer.common;

import battlecode.common.*;

/**
 * Utility class for spawn index calculation and unit type mapping.
 * Provides static methods to calculate spawn indices and map them to unit types.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SpawnCoordinator {
    
    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SpawnCoordinator() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
    
    /**
     * Calculate the next spawn index from the global counter.
     * @param globalCounter The global spawn counter
     * @return The spawn index (0, 1, or 2)
     */
    public static int calculateNextSpawnIndex(int globalCounter) {
        return globalCounter % 3;
    }
    
    /**
     * Get the UnitType for a given spawn index.
     * Mapping: 0 = SPLASHER, 1 = SOLDIER, 2 = MOPPER
     * @param spawnIndex The spawn index (0, 1, or 2)
     * @return The UnitType corresponding to the spawn index
     */
    public static UnitType getUnitTypeForSpawnIndex(int spawnIndex) {
        switch (spawnIndex) {
            case 0:
                return UnitType.SPLASHER;
            case 1:
                return UnitType.SOLDIER;
            case 2:
                return UnitType.MOPPER;
            default:
                // Should not happen, but return SPLASHER as default
                return UnitType.SPLASHER;
        }
    }
    
    /**
     * Get the name string for a given spawn index.
     * @param spawnIndex The spawn index (0, 1, or 2)
     * @return The name string for the spawn index
     */
    public static String getTypeNameForSpawnIndex(int spawnIndex) {
        switch (spawnIndex) {
            case 0:
                return "SPLASHER";
            case 1:
                return "SOLDIER";
            case 2:
                return "MOPPER";
            default:
                return "UNKNOWN";
        }
    }
}

