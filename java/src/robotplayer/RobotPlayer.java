package robotplayer;

import battlecode.common.*;

import java.util.Random;



/**
 * RobotPlayer is the class that describes your main robot strategy.
 * The run() method inside this class is like your main function: this is what we'll call once your robot
 * is created!
 */
public class RobotPlayer {
    /**
     * We will use this variable to count the number of turns this robot has been alive.
     * You can use static variables like this to save any information you want. Keep in mind that even though
     * these variables are static, in Battlecode they aren't actually shared between your robots.
     */
    static int turnCount = 0;

    /*
     * STATS for the mopper
     */
    static int hp = 50;
    static int paintCapacity = 100;
    static int paintCost = 100;
    static int moneyCost = 300;

    // Attack stats
    static int attackCost = 0;
    static float attackRadius = 2^(1/2); // Needs to be a float since mopper has an attack radius of sqrt(2)
    static int attackDamage = 10;
    static int attackCooldown = 30;

    static final int MOVEMENT_COOLDOWN_LIMIT = 10;
    static final int ATTACK_COOLDOWN_LIMIT = 10;

    /**
     * A random number generator.
     * We will use this RNG to make some random moves. The Random class is provided by the java.util.Random
     * import at the top of this file. Here, we *seed* the RNG with a constant number (6147); this makes sure
     * we get the same sequence of numbers every time this code is run. This is very useful for debugging!
     */
    static final Random rng = new Random(6147);

    /** Array containing all the possible movement directions. */
    static final Direction[] directions = {
        Direction.NORTH,
        Direction.NORTHEAST,
        Direction.EAST,
        Direction.SOUTHEAST,
        Direction.SOUTH,
        Direction.SOUTHWEST,
        Direction.WEST,
        Direction.NORTHWEST,
    };

    // Splasher-specific constants using official GameConstants
    static final int SPLASHER_ATTACK_COST = 50;
    static final int SPLASHER_ATTACK_COOLDOWN = 50;
    static final int SPLASHER_ATTACK_RANGE = 2; // 2 units (not √8)
    static final int SPLASHER_AOE_RADIUS_SQUARED = GameConstants.SPLASHER_ATTACK_AOE_RADIUS_SQUARED;
    static final int SPLASHER_OVERPAINT_RADIUS_SQUARED = GameConstants.SPLASHER_ATTACK_ENEMY_PAINT_RADIUS_SQUARED;
    static final int SPLASHER_DAMAGE = 100;
    static final int SPLASHER_VISION_RADIUS_SQUARED = 20; // √20 units
    static final int SPLASHER_PAINT_CAPACITY = 300;
    static final int LOW_PAINT_THRESHOLD = 50; // Below 50% triggers penalties
    static final int BYTECODE_LIMIT = GameConstants.ROBOT_BYTECODE_LIMIT;
    static final int MOVEMENT_COOLDOWN = GameConstants.MOVEMENT_COOLDOWN;
    static final int COOLDOWN_LIMIT = GameConstants.COOLDOWN_LIMIT;

    /**
     * run() is the method that is called when a robot is instantiated in the Battlecode world.
     * It is like the main function for your robot. If this method returns, the robot dies!
     *
     * @param rc  The RobotController object. You use it to perform actions from this robot, and to get
     *            information on its current status. Essentially your portal to interacting with the world.
     **/
    @SuppressWarnings("unused")
    public static void run(RobotController rc) throws GameActionException {
        // Hello world! Standard output is very useful for debugging.
        // Everything you say here will be directly viewable in your terminal when you run a match!
        //System.out.println("Mopper: I'm alive");

        // You can also use indicators to save debug notes in replays.
        rc.setIndicatorString("Mopper is active and ready to mop up the field!");

        while (true) {
            // This code runs during the entire lifespan of the robot, which is why it is in an infinite
            // loop. If we ever leave this loop and return from run(), the robot dies! At the end of the
            // loop, we call Clock.yield(), signifying that we've done everything we want to do.

            turnCount += 1;  // We have now been alive for one more turn!

            // Try/catch blocks stop unhandled exceptions, which cause your robot to explode.
            try {
                // The same run() function is called for every robot on your team, even if they are
                // different types. Here, we separate the control depending on the UnitType, so we can
                // use different strategies on different robots. If you wish, you are free to rewrite
                // this into a different control structure!
                switch (rc.getType()){
                    case SOLDIER: runSoldier(rc); break; 
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplasher(rc); break; 
                    default: runTower(rc); break;
                    }
                }
             catch (GameActionException e) {
                // Oh no! It looks like we did something illegal in the Battlecode world. You should
                // handle GameActionExceptions judiciously, in case unexpected events occur in the game
                // world. Remember, uncaught exceptions cause your robot to explode!
                System.out.println("GameActionException");
                e.printStackTrace();

            } catch (Exception e) {
                // Oh no! It looks like our code tried to do something bad. This isn't a
                // GameActionException, so it's more likely to be a bug in our code.
                System.out.println("Exception");
                e.printStackTrace();

            } finally {
                // Signify we've done everything we want to do, thereby ending our turn.
                // This will make our code wait until the next turn, and then perform this loop again.
                Clock.yield();
            }
            // End of loop: go back to the top. Clock.yield() has ended, so it's time for another turn!
        }

        // Your code should never reach here (unless it's intentional)! Self-destruction imminent...
    }

    /**
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException{
        // Pick a direction to build in.
        Direction dir = directions[rng.nextInt(directions.length)];
        MapLocation nextLoc = rc.getLocation().add(dir);
        // Pick a random robot type to build.
        int robotType = rng.nextInt(3);
        if (robotType == 0 && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
            rc.buildRobot(UnitType.SOLDIER, nextLoc);
            System.out.println("BUILT A SOLDIER");
        }
        else if (robotType == 1 && rc.canBuildRobot(UnitType.MOPPER, nextLoc)){
            rc.buildRobot(UnitType.MOPPER, nextLoc);
            System.out.println("BUILT A MOPPER");
        }
        else if (robotType == 2 && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)){
            rc.buildRobot(UnitType.SPLASHER, nextLoc);
            System.out.println("BUILT A SPLASHER");
        }

        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            System.out.println("Tower received message: '#" + m.getSenderID() + " " + m.getBytes());
        }

        // TODO: can we attack other bots?
    }

    //-----------------------start of the new version (calling new functions) of runSoldier call <-----------------

public static void runSoldier(RobotController rc) throws GameActionException {
    System.out.println("runSoldier called for robot at " + rc.getLocation());
    // Sense information about all visible nearby tiles.
    MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
    // Search for a nearby ruin to complete.
    MapInfo curRuin = null;
    for (MapInfo tile : nearbyTiles) {
        if (tile.hasRuin()) {
            curRuin = tile;
        }
    }
    if (curRuin != null) {
        MapLocation targetLoc = curRuin.getMapLocation();
        // NEW: Use smart movement to approach the ruin
        moveToObjective(rc, targetLoc);

        // Mark the pattern we need to draw to build a tower here if we haven't already.
        MapLocation shouldBeMarked = curRuin.getMapLocation().subtract(rc.getLocation().directionTo(targetLoc));
        if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)) {
            rc.markTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
            System.out.println("Trying to build a tower at " + targetLoc);
        }
        // Fill in any spots in the pattern with the appropriate paint.
        for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
            if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY) {
                boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                if (rc.canAttack(patternTile.getMapLocation()))
                    rc.attack(patternTile.getMapLocation(), useSecondaryColor);
            }
        }
        // Complete the ruin if we can.
        if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)) {
            rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
            rc.setTimelineMarker("Tower built", 0, 255, 0);
            System.out.println("Built a tower at " + targetLoc + "!");
        }
    } else {
        // NEW: If no ruin, prioritize enemy engagement
        attackNearestEnemy(rc);

        // Optionally, move toward a strategic location (e.g., center of map or rally point)
        // moveToObjective(rc, new MapLocation(10, 10));
    }

}
//-----------------------end of the new version (calling new functions) of runSoldier call <-----------------


    /** Here goes 2 new function for the soldier: 
     * One is called moveToObjective,
     * and another is called attackNearestEnemy.
     * The 
     */

    /** New Soldier Function 1: moveToObjective
     * The purpose for this function is let the soldier robot to make smart move toward to target
     * instead of doing a random movement.
    */
    public static void moveToObjective(RobotController rc, MapLocation target ) throws GameActionException{
        MapLocation currentLoc = rc.getLocation();
        // begin of test
        System.out.println("moveToObjective called. Current: " + currentLoc + ", Target: " + target);
        //end of test
        if (currentLoc.equals(target)) {
        // Already at the target location
        //start test
        System.out.println("Already at target location: " + target);
        //end test
        return;
        }
        //else, try to move directly toward the target
        Direction dir = currentLoc.directionTo(target); 
        if (rc.canMove(dir)) {
            //B_test
            System.out.println("Moving directly toward target in direction: " + dir);
            //end_test
            rc.move(dir);
            return;
        }
        // If blocked, try all directions and picks the one that gets closest to the target and is not blocked.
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
            //B_test
            System.out.println("Obstacle detected. Moving in alternative direction: " + bestDir);
            //end_test 
            rc.move(bestDir);
        }  else{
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

    // MOPPER CHANGES
    // =====================================================================================================

    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException{

        // first, try to refill paint from towers
        refillPaintFromTowers(rc);

        // transfer paint to an ally if possible
        transferPaintToAlly(rc);

        // Attempt to find an enemy tile and move there.
        // Attack the enemy tile if it is in range
        // if no enemy tile exists, move randomly.
        MapLocation enemyLoc = findEnemyTile(rc);
        Direction dir = null;                                               // placeholder direction variable - determine where to move the bot

        if (enemyLoc == null) {                                             // no enemy robot or enemy paint tile found in vision radius, move randomly
            moveTowardEnemyTile(rc, null);                              // move randomly
        } else {                                                            // found an enemy tile - move toward it and attack adjacent enemies
            dir = rc.getLocation().directionTo(enemyLoc);                   // get the direction toward the enemy tile

            if (enemyLoc.isAdjacentTo(rc.getLocation())) {                  // enemy tile is adjacent to current location
                RobotInfo enemyBot = rc.senseRobotAtLocation(enemyLoc);     // check if there is an enemy bot
                if (enemyBot != null) {                                     // enemy bot found
                    // there is an enemy robot, check team and type
                    Team enemyBotTeam = enemyBot.getTeam();                 // ensure the enemyBot is an opponent
                    UnitType enemyBotType = enemyBot.getType();             // confirm the enemyBot is a robot (not a tower)


                    if (enemyBotTeam == rc.getTeam().opponent() && 
                    (enemyBotType == UnitType.MOPPER || enemyBotType == UnitType.SOLDIER || enemyBotType == UnitType.SPLASHER)) {
                        // mop swing if possible, otherwise, do a standard attack
                        if (rc.canMopSwing(dir)){
                            if (rc.isActionReady()) {                       // do not mop swing if action is not ready
                                rc.mopSwing(dir);
                                System.out.println("Mop Swing! Booyah!");
                            }
                        } else {                                            // mop swing not possible
                            //System.out.println("Standard Mopper attack");
                            attackEnemyTile(rc, enemyLoc);                  // standard mopper attack
                        }
                    } else {                                                // enemy bot is a tower or bot is an ally
                        // move randomly
                        moveTowardEnemyTile(rc, null);                  // move randomly
                    }
                } else {                                                    // no enemy bot found, move toward enemy loc
                    attackEnemyTile(rc, enemyLoc);                          // standard mopper attack
                }
            } else {
                // at this point, the enemy tile is not adjacent to the current location
                moveTowardEnemyTile(rc, dir);                               // move toward the enemy tile
            }

        }

        

        // We can also move our code into different methods or classes to better organize it!
        updateEnemyRobots(rc);
    }

    // =====================================================================================================


    /*
     * Find the nearest tile with enemy paint and return its location
     * Otherwise, return the location of an enemy robot or no location (move randomly)
     */
    public static MapLocation findEnemyTile(RobotController rc) throws GameActionException {
        // sense nearby tiles in the vision radius
        MapInfo[] tiles = rc.senseNearbyMapInfos(-1);

        // check for nearby enemy robots
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());

        // the location to return
        MapLocation enemyLoc = null;

        // for each sensed tile, get location and paint value
        for (MapInfo tile: tiles) {
            MapLocation loc = tile.getMapLocation();
            PaintType paint = tile.getPaint();

            // get the direction toward the tile if the tile has enemy paint
            // try to move there if possible
            if (paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                enemyLoc = loc;
                return enemyLoc; // tile with enemy paint
            } 
        }

        // at this point, no tile with enemy paint was found. check for enemy robots
        for (RobotInfo enemyRobot : enemyRobots) {
            MapLocation tempEnemyLoc = enemyRobot.getLocation();

            // if the mopper is next to an enemy robot, return its location
            if (tempEnemyLoc.isAdjacentTo(rc.getLocation())) {
                enemyLoc = tempEnemyLoc;
                return enemyLoc; // tile with enemy
            }
        }

        // no enemy bot or tile with enemy paint was found.
        // return null, which informs the bot to move in a random direction otherwise
        return null;
    }

    /**
     * Move the mopper toward a tile with enemy paint or an enemy robot.
     * Move randomly if no enemies are found.
     * Ensure cooldown conditions are respected.
     */
    public static void moveTowardEnemyTile(RobotController rc, Direction dir) throws GameActionException {
        // check the robot's movement cooldown
        // if it is too high, return
        if (rc.getMovementCooldownTurns() >= MOVEMENT_COOLDOWN_LIMIT) {
            return;
        }
        
        // check if movement is ready
        if (!rc.isMovementReady()) {
            return;
        }

        // if direction is null, use a random direction
        if (dir == null) {
            dir = directions[rng.nextInt(directions.length)];
        }

        // move if allowed
        if (rc.canMove(dir)) {
            rc.move(dir);
        }
    }

    /*
     * Mopper: Attack an enemy tile 
     * This attack removes paint from the tile.
     */
    public static void attackEnemyTile(RobotController rc, MapLocation loc) throws GameActionException {

        // check if attack cooldown is not exceeded
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // check if action is ready
        if (!rc.isActionReady()) {
            return;
        }

        // assume attack cooldown is not exceeded
        if (rc.canAttack(loc)) {                    // if the mopper can attack the tile, it will only attack a tile with paint
            MapInfo tile = rc.senseMapInfo(loc);    // get the info about the tile
            

            // if the tile has enemy paint, attack that tile
            // mop away the enemy paint 
            if (tile.getPaint() == PaintType.ENEMY_PRIMARY || tile.getPaint() == PaintType.ENEMY_SECONDARY) {
                System.out.println("Mopper is attacking enemy tile!!!");
                rc.attack(loc);
            }

            
        }

    }

    // =====================================================================================================
    // The functions below deal with paint transfers.

    /**
     * Mopper: Try to get paint from towers if the paint capacity is low
     */
    public static void refillPaintFromTowers(RobotController rc) throws GameActionException {

        // don't try to refill from towers if cooldown is not less than 10
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // check if paint amount is < 100
        if (rc.getPaint() < 100) {

            // do not withdraw paint if cooldown is exceeded
            if (!rc.isActionReady()) {
                return;
            }

            // sense all ally robots near the user
            RobotInfo[] robotInfoList = rc.senseNearbyRobots(rc.getLocation(), -1, rc.getTeam()); 
    
            // check for paint towers
            for (RobotInfo towers: robotInfoList) {
                if (towers.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                    towers.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                    towers.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    // check if paint can be moved to the robot
                    // TODO: adjust paint amount to transfer
                    if (rc.canTransferPaint(towers.getLocation(), -100)) {
                        rc.transferPaint(towers.getLocation(), -100);
                        System.out.println("Tower refilling robot with 100 paint");
                        break;
                    }
                }
            }
        }

        // end
    }


    /*
     * Mopper: Transfer paint to a given ally robot
     * Moppers have a paint capacity of 100
     * 
     */
    public static void transferPaintToAlly(RobotController rc) throws GameActionException {
        // check if attack cooldown is not exceeded
        if (rc.getActionCooldownTurns() >= ATTACK_COOLDOWN_LIMIT) {
            return;
        }

        // confirm that the action is ready
        if (!rc.isActionReady()) {
            return;
        }

        // check if the robot has enough paint to transfer
        if (rc.getPaint() < 60) {
            return;
        }

        // sense all ally robots near the user
        RobotInfo[] robotInfoList = rc.senseNearbyRobots(rc.getLocation(), -1, rc.getTeam()); 

        for (RobotInfo info: robotInfoList) {
            
            // get ally location, paint amount, and type
            MapLocation loc = info.getLocation();           // location
            int allyPaintAmount = info.getPaintAmount();    // remaining paint
            UnitType allyType = info.getType();             // robot or tower

            // determine the condition for transferring paint
            // based on the total paint capacity of a specific robot
            int totalPaintAmount = 0;
            if (allyType == UnitType.SOLDIER) {
                totalPaintAmount = 200;
            } else if (allyType == UnitType.SPLASHER) {
                totalPaintAmount = 300;
            } else if (allyType == UnitType.MOPPER) {
                totalPaintAmount = 100;
            } else { // towers - TODO
                totalPaintAmount = 500;
            }
            // If the mopper can transfer paint to the location, it will do so
            // only transfer paint if the ally is a robot (not a tower) and the ally has 50% or less paint remaining
            if (allyType == UnitType.SOLDIER || allyType == UnitType.SPLASHER || allyType == UnitType.MOPPER) {
                int paint_to_transfer = 50;
                if (rc.canTransferPaint(loc, paint_to_transfer)){
                    if (allyPaintAmount < (0.5 * totalPaintAmount)) {
                        System.out.println("Transferring paint to ally");
                        rc.transferPaint(loc, paint_to_transfer);
                        break;
                    }
                }
            }

        }
        // end loop
    }

    // =============================================================================================
    // SPLASHER CODE BEGINS HERE


    /**
     * Run a single turn for a Splasher.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runSplasher(RobotController rc) throws GameActionException{
        // Check for zero paint penalty (lose 20 health per turn)
        if (rc.getPaint() == 0) {
            System.out.println("Splasher has zero paint - losing health!");
        }
        
        // Calculate and display clumping penalty
        int clumpingPenalty = calculateClumpingPenalty(rc);
        
        // Manage paint resources first
        managePaintResources(rc);
        
        // Update team communication
        updateTeamCommunication(rc);
        
        // Find and attack the best target
        MapLocation bestTarget = findBestAttackTarget(rc);
        if (bestTarget != null && shouldAttack(rc, bestTarget)) {
            rc.attack(bestTarget);
            System.out.println("Splasher attacked target at " + bestTarget);
        }
        
        // Move toward strategic positions or enemies
        moveTowardTarget(rc, bestTarget);
        
        // Update indicators with comprehensive status
        String indicator = "Splasher - Paint: " + rc.getPaint() + "/" + SPLASHER_PAINT_CAPACITY;
        if (clumpingPenalty > 0) {
            indicator += ", Clump: " + clumpingPenalty;
        }
        if (rc.getActionCooldownTurns() > 0) {
            indicator += ", Action CD: " + rc.getActionCooldownTurns();
        }
        if (rc.getMovementCooldownTurns() > 0) {
            indicator += ", Move CD: " + rc.getMovementCooldownTurns();
        }
        
        // Add bytecode awareness
        indicator += ", Bytecode: " + Clock.getBytecodeNum() + "/" + BYTECODE_LIMIT;
        rc.setIndicatorString(indicator);
    }

    /**
     * Find the best attack target for AoE splash attack
     */
    private static MapLocation findBestAttackTarget(RobotController rc) throws GameActionException {
        MapLocation bestTarget = null;
        int bestScore = 0;
        
        // Look for enemy towers within attack range (2 units)
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(SPLASHER_ATTACK_RANGE, rc.getTeam().opponent());
        
        for (RobotInfo enemy : nearbyEnemies) {
            if (enemy.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                
                // Calculate how many enemies would be hit by AoE
                int score = calculateAoEScore(rc, enemy.location);
                if (score > bestScore) {
                    bestScore = score;
                    bestTarget = enemy.location;
                }
            }
        }
        
        // If no towers found, look for any enemies
        if (bestTarget == null) {
            for (RobotInfo enemy : nearbyEnemies) {
                int score = calculateAoEScore(rc, enemy.location);
                if (score > bestScore) {
                    bestScore = score;
                    bestTarget = enemy.location;
                }
            }
        }
        
        return bestTarget;
    }

    /**
     * Calculate the score for attacking a specific location (how many enemies in AoE)
     */
    private static int calculateAoEScore(RobotController rc, MapLocation target) throws GameActionException {
        int score = 0;
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(target, SPLASHER_AOE_RADIUS_SQUARED, rc.getTeam().opponent());
        
        for (RobotInfo enemy : nearbyEnemies) {
            // Prioritize towers
            if (enemy.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                enemy.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                score += 3; // Higher weight for towers
            } else {
                score += 1; // Regular weight for other units
            }
        }
        
        return score;
    }

    /**
     * Check if we should attack the given target
     */
    private static boolean shouldAttack(RobotController rc, MapLocation target) throws GameActionException {
        // Check if we have enough paint
        if (rc.getPaint() < SPLASHER_ATTACK_COST) {
            return false;
        }
        
        // Check if action is ready (cooldown check)
        if (!rc.isActionReady()) {
            return false;
        }
        
        // Check if we can attack the target
        if (!rc.canAttack(target)) {
            return false;
        }
        
        // Check if we can paint the target location
        if (!rc.canPaint(target)) {
            return false;
        }
        
        // Check if target is within range (2 units)
        int distanceSquared = rc.getLocation().distanceSquaredTo(target);
        if (distanceSquared > SPLASHER_ATTACK_RANGE * SPLASHER_ATTACK_RANGE) {
            return false;
        }
        
        return true;
    }

    /**
     * Move toward a target location or explore if no target
     */
    private static void moveTowardTarget(RobotController rc, MapLocation target) throws GameActionException {
        // Check if movement cooldown is below COOLDOWN_LIMIT (as per spec)
        if (rc.getMovementCooldownTurns() >= COOLDOWN_LIMIT) {
            return;
        }
        
        if (target != null) {
            // Move toward the target
            Direction dir = rc.getLocation().directionTo(target);
            if (rc.canMove(dir)) {
                rc.move(dir);
                return;
            }
            
            // If can't move directly, try adjacent directions
            Direction[] adjacentDirs = {dir.rotateLeft(), dir.rotateRight()};
            for (Direction adjDir : adjacentDirs) {
                if (rc.canMove(adjDir)) {
                    rc.move(adjDir);
                    return;
                }
            }
        }
        
        // If no target or can't move toward target, move randomly
        Direction dir = directions[rng.nextInt(directions.length)];
        if (rc.canMove(dir)) {
            rc.move(dir);
        }
    }

    /**
     * Update team communication - send and receive messages
     */
    private static void updateTeamCommunication(RobotController rc) throws GameActionException {
        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            System.out.println("Splasher received message: '#" + m.getSenderID() + " " + m.getBytes());
        }
        
        // Send enemy location information to nearby allies
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(SPLASHER_VISION_RADIUS_SQUARED, rc.getTeam().opponent());
        if (nearbyEnemies.length > 0 && turnCount % 10 == 0) { // Send every 10 turns
            RobotInfo[] nearbyAllies = rc.senseNearbyRobots(SPLASHER_VISION_RADIUS_SQUARED, rc.getTeam());
            for (RobotInfo ally : nearbyAllies) {
                if (rc.canSendMessage(ally.location, nearbyEnemies.length)) {
                    rc.sendMessage(ally.location, nearbyEnemies.length);
                }
            }
        }
    }

    /**
     * Manage paint resources - withdraw from allied towers if needed
     */
    private static void managePaintResources(RobotController rc) throws GameActionException {
        // If paint is low (less than 100), try to withdraw from nearby allied towers
        if (rc.getPaint() < 100) {
            // Check if action cooldown is below COOLDOWN_LIMIT (required for paint transfer)
            if (rc.getActionCooldownTurns() >= COOLDOWN_LIMIT) {
                return;
            }
            
            RobotInfo[] nearbyAllies = rc.senseNearbyRobots(2, rc.getTeam()); // Within √2 range for paint transfer
            
            for (RobotInfo ally : nearbyAllies) {
                // Look for allied towers
                if (ally.getType() == UnitType.LEVEL_ONE_PAINT_TOWER || 
                    ally.getType() == UnitType.LEVEL_TWO_PAINT_TOWER || 
                    ally.getType() == UnitType.LEVEL_THREE_PAINT_TOWER) {
                    
                    // Try to withdraw paint (negative amount means withdraw)
                    int withdrawAmount = Math.min(50, SPLASHER_PAINT_CAPACITY - rc.getPaint()); // Don't exceed capacity
                    if (rc.canTransferPaint(ally.location, -withdrawAmount)) {
                        rc.transferPaint(ally.location, -withdrawAmount);
                        System.out.println("Splasher withdrew " + withdrawAmount + " paint from tower");
                        break; // Only withdraw from one tower per turn
                    }
                }
            }
        }
    }

    /**
     * Calculate clumping penalty based on adjacent allied robots
     */
    private static int calculateClumpingPenalty(RobotController rc) throws GameActionException {
        MapLocation currentLoc = rc.getLocation();
        int adjacentAllies = 0;
        
        // Check all 8 adjacent squares for allied robots
        for (Direction dir : directions) {
            MapLocation adjacentLoc = currentLoc.add(dir);
            RobotInfo[] robotsAtLoc = rc.senseNearbyRobots(adjacentLoc, 0, rc.getTeam());
            if (robotsAtLoc.length > 0) {
                adjacentAllies++;
            }
        }
        
        // Clumping penalty is 1 × number of adjacent allied bots
        // Doubled while in enemy territory
        int penalty = adjacentAllies;
        
        // Check if we're in enemy territory (simplified check)
        MapInfo currentTile = rc.senseMapInfo(currentLoc);
        if (currentTile.getPaint().isEnemy()) {
            penalty *= 2; // Doubled in enemy territory
        }
        
        return penalty;
    }

    // =====================================================================================================


    public static void updateEnemyRobots(RobotController rc) throws GameActionException{
        // Sensing methods can be passed in a radius of -1 to automatically 
        // use the largest possible value.
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0){
            rc.setIndicatorString("There are nearby enemy robots! Scary!");
            // Save an array of locations with enemy robots in them for possible future use.
            MapLocation[] enemyLocations = new MapLocation[enemyRobots.length];
            for (int i = 0; i < enemyRobots.length; i++){
                enemyLocations[i] = enemyRobots[i].getLocation();
            }
            RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
            // Occasionally try to tell nearby allies how many enemy robots we see.
            if (rc.getRoundNum() % 20 == 0){
                for (RobotInfo ally : allyRobots){
                    if (rc.canSendMessage(ally.location, enemyRobots.length)){
                        rc.sendMessage(ally.location, enemyRobots.length);
                    }
                }
            }
        }
    }
}
