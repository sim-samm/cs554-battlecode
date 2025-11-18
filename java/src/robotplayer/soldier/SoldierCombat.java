package robotplayer.soldier;

import battlecode.common.*;

/**
 * Handles enemy engagement and combat logic for soldiers.
 * Finds and attacks nearest enemies, or explores when no enemies are present.
 * 
 * This is a utility class and cannot be instantiated.
 */
public final class SoldierCombat {

    /**
     * The purpose of this function is to let the soldier robot 
     * to actively seek out and attack the nearest enemy robot if no ruins are present.
     * If no enemies are found, the soldier will explore by moving randomly to search for new areas.
     * 
     * @param rc The RobotController instance
     * @param directions Array of all possible directions for movement
     */
    public static void attackNearestEnemy(RobotController rc, Direction[] directions) throws GameActionException {
        // Sense all nearby enemy robots
        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        System.out.println("attackNearestEnemy called. Enemies found: " + (enemies != null ? enemies.length : 0));
        
        // Find the nearest enemy
        RobotInfo nearestEnemy = findNearestEnemy(rc, enemies);
        
        if (nearestEnemy == null) {
            // No enemies nearby - explore by moving randomly
            System.out.println("No enemies nearby. Exploring by moving randomly.");
            SoldierMovement.moveTowardEnemyOrExplore(rc, directions, null);
            return;
        }
        
        // Attack the closest enemy if possible
        if (rc.canAttack(nearestEnemy.getLocation())) {
            System.out.println("Attacking nearest enemy at: " + nearestEnemy.getLocation());
            rc.attack(nearestEnemy.getLocation());
        } else {
            System.out.println("Nearest enemy not in attack range.");
            // Move toward the enemy if we can't attack yet
            SoldierMovement.moveTowardEnemyOrExplore(rc, directions, nearestEnemy);
        }
    }

    /**
     * Helper function: findNearestEnemy
     * Finds the nearest enemy robot from an array of enemies.
     * 
     * @param rc The RobotController instance
     * @param enemies Array of enemy robots
     * @return RobotInfo of the nearest enemy, or null if no enemies
     */
    private static RobotInfo findNearestEnemy(RobotController rc, RobotInfo[] enemies) {
        if (enemies == null || enemies.length == 0) {
            return null;
        }
        
        RobotInfo nearestEnemy = null;
        int minDist = Integer.MAX_VALUE;
        MapLocation myLoc = rc.getLocation();
        
        for (RobotInfo enemy : enemies) {
            int dist = myLoc.distanceSquaredTo(enemy.getLocation());
            if (dist < minDist) {
                minDist = dist;
                nearestEnemy = enemy;
            }
        }
        
        return nearestEnemy;
    }

    /**
     * Private constructor to prevent instantiation.
     * This is a utility class and should not be instantiated.
     */
    private SoldierCombat() {
        throw new AssertionError("Utility class cannot be instantiated");
    }
}

