package robotplayer.tower;

import battlecode.common.*;
import robotplayer.RobotPlayer;

/**
 * Manages spawn index calculation and coordination for towers.
 */
public class TowerSpawnCoordinator {
    
    /**
     * Calculate spawn index based on messages, location hash, and round number.
     * Updates globalSpawnCounter static variable.
     * @param rc RobotController instance
     * @param maxCounterFromMessages Maximum counter value from messages, or -1 if none
     * @param towerLoc Location of the tower
     * @param roundNum Current round number
     * @return The calculated spawn index (0, 1, or 2)
     */
    public int calculateSpawnIndex(RobotController rc, int maxCounterFromMessages, MapLocation towerLoc, int roundNum) {
        // Use location-based offset to ensure different towers spawn different types on same round
        // This creates a distributed round-robin pattern across towers
        // Use a better hash function to ensure different towers get different offsets
        // Multiply by larger primes to reduce collisions
        int locationHash = ((towerLoc.x * 73856093) ^ (towerLoc.y * 19349663)) % 3;
        if (locationHash < 0) locationHash = -locationHash; // Ensure positive
        
        // Always use location-based offset to prevent all towers from syncing to same counter
        // This ensures different towers spawn different types on the same round
        // Strategy: Counter only advances after successful builds, not based on round number
        // This prevents counter from advancing when production is blocked
        int towerOffset = locationHash; // Each tower gets a unique offset (0, 1, or 2)
        
        // Determine base counter - prioritize messages, then use previous counter, only initialize if needed
        if (maxCounterFromMessages >= 0) {
            // We have messages - use the maximum counter from other towers
            // Round to nearest multiple of 3 to maintain alignment, then add location offset
            int messageBase = (maxCounterFromMessages / 3) * 3;
            RobotPlayer.globalSpawnCounter = messageBase + towerOffset;
            return calculateNextSpawnIndex(RobotPlayer.globalSpawnCounter);
        } else if (RobotPlayer.globalSpawnCounter >= 0) {
            // We have a previous counter - use it (it already includes location offset)
            // Counter is frozen when production is blocked, only advances after successful builds
            // Just recalculate spawn index from it
            return calculateNextSpawnIndex(RobotPlayer.globalSpawnCounter);
        } else {
            // First spawn - initialize counter with round number + location offset
            int baseCounter = roundNum * 3;
            RobotPlayer.globalSpawnCounter = baseCounter + towerOffset;
            return calculateNextSpawnIndex(RobotPlayer.globalSpawnCounter);
        }
    }
    
    /**
     * Calculate the next spawn index from the global counter.
     * @param globalCounter The global spawn counter
     * @return The spawn index (0, 1, or 2)
     */
    public int calculateNextSpawnIndex(int globalCounter) {
        return globalCounter % 3;
    }
}

