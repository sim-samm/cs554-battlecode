package robotplayer.tower;

import battlecode.common.*;

/**
 * Calculates optimal AoE attack center points for defense towers.
 * Uses simple centroid-based calculation with fallback to closest enemy.
 * 
 * Kept simple per evaluation requirements to minimize bytecode usage.
 */
public class DefenseTowerAoECalculator {
    
    /**
     * Finds the optimal center point for AoE attack to maximize enemy hits.
     * Uses a simple heuristic: the centroid of enemy positions.
     * 
     * @param towerLoc The tower's location
     * @param enemies Array of enemy robots
     * @param attackRangeSquared The attack range squared
     * @return The optimal center location, or null if no enemies in range
     */
    public MapLocation findOptimalCenter(MapLocation towerLoc, RobotInfo[] enemies, 
                                         int attackRangeSquared) {
        if (enemies.length == 0) {
            return null;
        }
        
        MapLocation centroid = calculateCentroid(towerLoc, enemies, attackRangeSquared);
        
        if (centroid == null) {
            return null;
        }
        
        // If centroid is out of range, use the closest enemy location instead
        if (towerLoc.distanceSquaredTo(centroid) > attackRangeSquared) {
            return findClosestInRange(towerLoc, enemies, attackRangeSquared);
        }
        
        return centroid;
    }
    
    /**
     * Calculates the centroid (center of mass) of enemies in range.
     * @param towerLoc The tower's location
     * @param enemies Array of enemy robots
     * @param attackRangeSquared The attack range squared
     * @return The centroid location, or null if no enemies in range
     */
    private MapLocation calculateCentroid(MapLocation towerLoc, RobotInfo[] enemies, 
                                         int attackRangeSquared) {
        int sumX = 0;
        int sumY = 0;
        int count = 0;
        
        for (RobotInfo enemy : enemies) {
            if (towerLoc.distanceSquaredTo(enemy.location) <= attackRangeSquared) {
                sumX += enemy.location.x;
                sumY += enemy.location.y;
                count++;
            }
        }
        
        if (count == 0) {
            return null;
        }
        
        int centerX = sumX / count;
        int centerY = sumY / count;
        return new MapLocation(centerX, centerY);
    }
    
    /**
     * Finds the closest enemy location within attack range.
     * @param towerLoc The tower's location
     * @param enemies Array of enemy robots
     * @param attackRangeSquared The attack range squared
     * @return The closest enemy location in range, or null if none found
     */
    private MapLocation findClosestInRange(MapLocation towerLoc, RobotInfo[] enemies, 
                                          int attackRangeSquared) {
        if (enemies.length == 0) {
            return null;
        }
        
        MapLocation closest = null;
        int closestDist = Integer.MAX_VALUE;
        
        for (RobotInfo enemy : enemies) {
            int dist = towerLoc.distanceSquaredTo(enemy.location);
            if (dist < closestDist && dist <= attackRangeSquared) {
                closestDist = dist;
                closest = enemy.location;
            }
        }
        
        return closest;
    }
}

