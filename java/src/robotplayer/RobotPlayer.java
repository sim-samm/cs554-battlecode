package robotplayer;

import battlecode.common.*;

import java.util.Random;

/**
 * COMBINED CODE THAT INCLUDES MODIFIED CODE FOR ALL THREE ROBOTS
 */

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
                /*switch (rc.getType()){
                    case SOLDIER: runSoldier(rc); break; 
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplasher(rc); break; 
                    default: runTower(rc); break;
                    }
                }*/
			switch (rc.getType()){
    				case SOLDIER: runSoldier(rc); break; 
    				case MOPPER: runMopper(rc); break;
    				case SPLASHER: runSplasher(rc); break;
    				// Defense towers
    				case LEVEL_ONE_DEFENSE_TOWER:
    				case LEVEL_TWO_DEFENSE_TOWER:
    				case LEVEL_THREE_DEFENSE_TOWER:
        				runDefenseTower(rc);
        				break;
    				// Other towers (money and paint)
    				case LEVEL_ONE_MONEY_TOWER:
    				case LEVEL_TWO_MONEY_TOWER:
    				case LEVEL_THREE_MONEY_TOWER:
    				case LEVEL_ONE_PAINT_TOWER:
    				case LEVEL_TWO_PAINT_TOWER:
    				case LEVEL_THREE_PAINT_TOWER:
        				runResourceTower(rc);
        				break;
    				default: 
        				runTower(rc); 
        				break;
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
        SoldierFunctions.moveToObjective(rc, targetLoc, directions);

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
        SoldierFunctions.attackNearestEnemy(rc);

        // Optionally, move toward a strategic location (e.g., center of map or rally point)
        // moveToObjective(rc, new MapLocation(10, 10));
    }

}
//-----------------------end of the new version (calling new functions) of runSoldier call <-----------------

    // MOPPER CHANGES
    // =====================================================================================================

    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException{

        // first, try to refill paint from towers
        MopperFunctions.refillPaintFromTowers(rc);

        // transfer paint to an ally if possible
        MopperFunctions.transferPaintToAlly(rc);

        // Attempt to find an enemy tile and move there.
        // Attack the enemy tile if it is in range
        // if no enemy tile exists, move randomly.
        MapLocation enemyLoc = MopperFunctions.findEnemyTile(rc);
        Direction dir = null;                                               // placeholder direction variable - determine where to move the bot

        if (enemyLoc == null) { 
            dir = directions[rng.nextInt(directions.length)];                                            // no enemy robot or enemy paint tile found in vision radius, move randomly
            MopperFunctions.moveTowardEnemyTile(rc, null, dir);                              // move randomly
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
                            MopperFunctions.attackEnemyTile(rc, enemyLoc);                  // standard mopper attack
                        }
                    } else {                                                // enemy bot is a tower or bot is an ally
                        // move randomly
                        dir = directions[rng.nextInt(directions.length)];
                        MopperFunctions.moveTowardEnemyTile(rc, null, dir);                  // move randomly
                    }
                } else {                                                    // no enemy bot found, move toward enemy loc
                    MopperFunctions.attackEnemyTile(rc, enemyLoc);                          // standard mopper attack
                }
            } else {
                // at this point, the enemy tile is not adjacent to the current location
                
                MopperFunctions.moveTowardEnemyTile(rc, dir, null);                               // move toward the enemy tile
            }

        }

        

        // We can also move our code into different methods or classes to better organize it!
        updateEnemyRobots(rc);
    }

    // =====================================================================================================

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
        int clumpingPenalty = SplasherFunctions.calculateClumpingPenalty(rc);
        
        // Manage paint resources first
        SplasherFunctions.managePaintResources(rc);
        
        // Update team communication
        SplasherFunctions.updateTeamCommunication(rc);
        
        // Find and attack the best target
        MapLocation bestTarget = SplasherFunctions.findBestAttackTarget(rc);
        if (bestTarget != null && SplasherFunctions.shouldAttack(rc, bestTarget)) {
            rc.attack(bestTarget);
            System.out.println("Splasher attacked target at " + bestTarget);
        }
        
        // Move toward strategic positions or enemies
        SplasherFunctions.moveTowardTarget(rc, bestTarget);
        
        // Update indicators with comprehensive status
        String indicator = "Splasher - Paint: " + rc.getPaint() + "/" + SplasherFunctions.SPLASHER_PAINT_CAPACITY;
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
        indicator += ", Bytecode: " + Clock.getBytecodeNum() + "/" + SplasherFunctions.BYTECODE_LIMIT;
        rc.setIndicatorString(indicator);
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

// =============================================================================================
// TOWER CODE BEGINS HERE

/**
 * Run a single turn for a Defense Tower.
 * Defense towers actively attack enemies and provide buffs to allied towers.
 */

public static void runDefenseTower(RobotController rc) throws GameActionException {
    DefenseTowerFunctions.runDefenseTower(rc);
    
    // Also handle standard tower tasks like communication
    handleTowerCommunication(rc);
}

/**
 * Run a single turn for Money and Paint generating towers.
 * These towers focus on resource generation and unit spawning.
 */

public static void runResourceTower(RobotController rc) throws GameActionException {
    // Spawn units if we have resources
    trySpawnUnits(rc);
    
    // Handle communication
    handleTowerCommunication(rc);
    
    // Passive resource generation happens automatically
    String towerType = rc.getType().toString().contains("MONEY") ? "Money" : "Paint";
    int level = getTowerLevel(rc);
    rc.setIndicatorString(towerType + " Tower L" + level + " | Paint: " + rc.getPaint() + 
                         " | Chips: " + rc.getChips());
}

/**
 * Attempts to spawn units from a tower.
 * Prioritizes unit types based on current game state.
 */


private static void trySpawnUnits(RobotController rc) throws GameActionException {
    // Only spawn if action is ready
    if (!rc.isActionReady()) {
        return;
    }
    
    // Try to spawn in a random direction
    Direction dir = directions[rng.nextInt(directions.length)];
    MapLocation spawnLoc = rc.getLocation().add(dir);
    
    // Simple spawn priority: Soldiers > Splashers > Moppers
    // You can make this more sophisticated based on game state
    int chips = rc.getChips();
    int paint = rc.getPaint();
    
    // Soldiers: Good all-around unit
    if (chips >= 250 && paint >= 200 && rc.canBuildRobot(UnitType.SOLDIER, spawnLoc)) {
        rc.buildRobot(UnitType.SOLDIER, spawnLoc);
        System.out.println("Spawned SOLDIER at " + spawnLoc);
        return;
    }
    
    // Splashers: Area control
    if (chips >= 400 && paint >= 300 && rc.canBuildRobot(UnitType.SPLASHER, spawnLoc)) {
        rc.buildRobot(UnitType.SPLASHER, spawnLoc);
        System.out.println("Spawned SPLASHER at " + spawnLoc);
        return;
    }
    
    // Moppers: Support and paint transfer
    if (chips >= 300 && paint >= 100 && rc.canBuildRobot(UnitType.MOPPER, spawnLoc)) {
        rc.buildRobot(UnitType.MOPPER, spawnLoc);
        System.out.println("Spawned MOPPER at " + spawnLoc);
        return;
    }
}

/**
 * Handles message reading and broadcasting for all tower types.
 */

private static void handleTowerCommunication(RobotController rc) throws GameActionException {
    // Read incoming messages
    Message[] messages = rc.readMessages(-1);
    for (Message m : messages) {
        System.out.println("Tower received message from #" + m.getSenderID() + ": " + m.getBytes());
        
        // You can process messages here based on content
        // For example, coordinate attacks, request units, etc.
    }
    
    // Towers can broadcast to other nearby towers
    // Example: Share enemy position information
    RobotInfo[] enemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
    if (enemies.length > 0 && rc.getRoundNum() % 10 == 0) {
        // Broadcast to nearby towers that enemies are present
        RobotInfo[] nearbyTowers = rc.senseNearbyRobots(-1, rc.getTeam());
        for (RobotInfo tower : nearbyTowers) {
            if (rc.canSendMessage(tower.location, enemies.length)) {
                rc.sendMessage(tower.location, enemies.length);
            }
        }
    }
}

/**
 * Helper method to get tower level from UnitType.
 */


private static int getTowerLevel(RobotController rc) {
    String typeName = rc.getType().toString();
    if (typeName.contains("THREE")) return 3;
    if (typeName.contains("TWO")) return 2;
    return 1;
}
}
