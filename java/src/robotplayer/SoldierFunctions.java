package robotplayer;

// Battlecode stuff
import battlecode.common.*;

public class SoldierFunctions {


    /** Here goes 2 new function for the soldier: 
     * One is called moveToObjective,
     * and another is called attackNearestEnemy.
     * The 
     */

    /** New Soldier Function 1: moveToObjective
     * The purpose for this function is let the soldier robot to make smart move toward to target
     * instead of doing a random movement.
     * 
     * Implements Bug Zero style obstacle evasion:
     * - Attempts to move directly toward target (D_Goal)
     * - If blocked, rotates 45 degrees to find adjacent evasion direction (D_Evasion)
     * - Executes one-step evasion, then re-attempts goal direction next turn
     */
    public static void moveToObjective(RobotController rc, MapLocation target, Direction[] directions ) throws GameActionException{
        // Check if movement is ready (cooldown check)
        if (!rc.isMovementReady()) {
            return;
        }
        
        MapLocation currentLoc = rc.getLocation();
        // begin of test
        System.out.println("moveToObjective called. Current: " + currentLoc + ", Target: " + target);
        //end of test
        
        // Precondition: Already at the target location
        if (currentLoc.equals(target)) {
            //start test
            System.out.println("Already at target location: " + target);
            //end test
            return;
        }
        
        // Step 1 & 2: Attempt to move directly toward the target (D_Goal)
        Direction dir = currentLoc.directionTo(target); 
        if (rc.canMove(dir)) {
            // Moving directly toward target in direction: D_Goal
            System.out.println("Moving directly toward target in direction: " + dir);
            rc.move(dir);
            return;
        }
        
        // Step 2: System confirms D_Goal movement is blocked
        // Step 3: Initiate obstacle evasion by checking an adjacent direction (D_Evasion)
        // Rotate 45 degrees left to find adjacent evasion direction
        Direction evasionDir = dir.rotateLeft();
        
        // Step 4: Check if D_Evasion movement is possible
        if (rc.canMove(evasionDir)) {
            // Step 5: Execute the evasion move
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            // Step 6: Movement executed and cooldown applied by Battlecode engine
            // Step 7: Next turn will re-attempt D_Goal (natural flow - moveToObjective called each turn)
            return;
        }
        
        // If left rotation is blocked, try right rotation (45 degrees right)
        evasionDir = dir.rotateRight();
        if (rc.canMove(evasionDir)) {
            System.out.println("Obstacle detected. Executing one-step evasion in direction: " + evasionDir);
            rc.move(evasionDir);
            return;
        }
        
        // If both adjacent directions are blocked, fall back to best alternative direction
        // This handles edge cases where immediate evasion isn't possible
        int bestDist = currentLoc.distanceSquaredTo(target);
        Direction bestDir = null;
        for (Direction altDir : directions) {
            MapLocation nextLoc = currentLoc.add(altDir);
            int dist = nextLoc.distanceSquaredTo(target);
            if (rc.canMove(altDir) && dist < bestDist) {
                bestDist = dist;
                bestDir = altDir;
            }
        }
        if (bestDir != null) {
            System.out.println("Both adjacent directions blocked. Moving in best alternative direction: " + bestDir);
            rc.move(bestDir);
        } else {
            System.out.println("No valid move found this turn.");
        }
        // If no move is possible, do nothing this turn
    }

    /** New Soldier Function 2: attackNearestEnemy
     * The purpose of this function is to let the soldier robot 
     * to actively seek out and attack the nearest enemy robot if no ruins are present.
    */
    public static void attackNearestEnemy(RobotController rc) throws GameActionException{
        // Sense all nearby enemy robots
        RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        //test
        System.out.println("attackNearestEnemy called. Enemies found: " + enemies.length);
        //end test
        if (enemies.length == 0) {
        // No enemies nearby, nothing to attack
        //test
        System.out.println("No enemies nearby.");
        //end test
        return;
        }
        // Find the closest enemy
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
        // Attack the closest enemy if possible
        if (nearestEnemy != null && rc.canAttack(nearestEnemy.getLocation())) {
            //test
            System.out.println("Attacking nearest enemy at: " + nearestEnemy.getLocation());
            //end test
            rc.attack(nearestEnemy.getLocation());
        } else{
            System.out.println("Nearest enemy not in attack range.");
        }
    }
}
