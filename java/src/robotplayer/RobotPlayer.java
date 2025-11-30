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

    /**
     * Counter to track which robot type to spawn next in round-robin fashion.
     * 0 = SOLDIER, 1 = MOPPER, 2 = SPLASHER
     * Note: This is per-tower, but we'll use messages to coordinate globally
     */
    static int spawnIndex = 0;
    
    /**
     * Global spawn counter tracked via messages.
     * Towers broadcast the next spawn index after building.
     */
    public static int globalSpawnCounter = -1;

    /**
     * Tower saving state: tracks whether tower should halt production to save chips.
     * Set to true when receiving SAVE_CHIPS message (value 1111).
     * Set to false when chips >= 1400 (buffer safety mechanism - protects 1000 chips needed for construction).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static boolean savingChips = false;

    /**
     * Last round when TOWER_BUILT message was relayed by this tower.
     * Used for deduplication to prevent multiple relays in the same round (conserves message budget).
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int lastTowerBuiltRound = -1;

    /**
     * Best estimate of global Splasher count from messages.
     * Messages with values 4000-4999 contain Splasher count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int globalSplasherCount = -1;

    /**
     * Best estimate of global Mopper count from messages.
     * Messages with values 5000-5999 contain Mopper count updates.
     * Each tower maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static int globalMopperCount = -1;

    /**
     * Best estimate of global Money Tower count from messages.
     * Messages with values 6000-6999 contain Money Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 1 to reflect the starting Money Tower (Level 2) that each team begins with.
     */
    public static int globalMoneyTowerCount = 1;

    /**
     * Best estimate of global Paint Tower count from messages.
     * Messages with values 7000-7999 contain Paint Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 1 to reflect the starting Paint Tower (Level 2) that each team begins with.
     */
    public static int globalPaintTowerCount = 1;

    /**
     * Best estimate of global Defense Tower count from messages.
     * Messages with values 8000-8999 contain Defense Tower count updates.
     * Each robot maintains its own estimate based on received messages.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     * Initialized to 0 as teams start with no Defense Towers.
     */
    public static int globalDefenseTowerCount = 0;

    /**
     * Flag to track if this tower has already broadcasted its type count.
     * Used to ensure newly built towers broadcast their type count on first turn.
     * Note: Static variables in Battlecode are NOT shared between robots - each robot has its own copy.
     */
    public static boolean hasBroadcastedTowerType = false;

    /**
     * Get the current global Money Tower count.
     * @return Best estimate of global Money Tower count (defaults to 1, reflecting starting state)
     */
    public static int getGlobalMoneyTowerCount() {
        return globalMoneyTowerCount;
    }

    /**
     * Get the current global Paint Tower count.
     * @return Best estimate of global Paint Tower count (defaults to 1, reflecting starting state)
     */
    public static int getGlobalPaintTowerCount() {
        return globalPaintTowerCount;
    }

    /**
     * Get the current global Defense Tower count.
     * @return Best estimate of global Defense Tower count (defaults to 0, reflecting starting state)
     */
    public static int getGlobalDefenseTowerCount() {
        return globalDefenseTowerCount;
    }

    /**
     * Set the global Money Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalMoneyTowerCount(int count) {
        globalMoneyTowerCount = count;
    }

    /**
     * Set the global Paint Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalPaintTowerCount(int count) {
        globalPaintTowerCount = count;
    }

    /**
     * Set the global Defense Tower count.
     * Used by SoldierTowerCountManager to update counts after tower completion.
     * @param count The new count value
     */
    public static void setGlobalDefenseTowerCount(int count) {
        globalDefenseTowerCount = count;
    }

    /**
     * Mopper utility quota - minimum number of Moppers to maintain for cleanup and paint transfer.
     * Moppers should only be built if count falls below this threshold.
     */
    private static final int MOPPER_UTILITY_QUOTA = 3;
    
    /**
     * Soldier utility quota - minimum number of Soldiers to maintain for tower building.
     * Soldiers should only be built if count falls below this threshold.
     */
    private static final int SOLDIER_UTILITY_QUOTA = 2;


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
    public static final Random rng = new Random(6147);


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

        // You can also use indicators to save debug notes in replays.
        //rc.setIndicatorString("Mopper is active and ready to mop up the field!");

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
                    case SOLDIER: 
                        UnitHandler handler = UnitHandlerFactory.create(rc);
                        if (handler != null) {
                            handler.run(rc);
                        }
                        break; 
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplasher(rc); break;
                    case LEVEL_ONE_PAINT_TOWER:
                    case LEVEL_TWO_PAINT_TOWER:
                    case LEVEL_THREE_PAINT_TOWER:
                        UnitHandler towerHandler = UnitHandlerFactory.create(rc);
                        if (towerHandler != null) {
                            towerHandler.run(rc);
                        }
                        break;
                    case LEVEL_ONE_MONEY_TOWER:
                    case LEVEL_TWO_MONEY_TOWER:
                    case LEVEL_THREE_MONEY_TOWER:
                        UnitHandler moneyTowerHandler = UnitHandlerFactory.create(rc);
                        if (moneyTowerHandler != null) {
                            moneyTowerHandler.run(rc);
                        }
                        break;
                    case LEVEL_ONE_DEFENSE_TOWER:
                    case LEVEL_TWO_DEFENSE_TOWER:
                    case LEVEL_THREE_DEFENSE_TOWER:
                        UnitHandler defenseTowerHandler = UnitHandlerFactory.create(rc);
                        if (defenseTowerHandler != null) {
                            defenseTowerHandler.run(rc);
                        }
                        break;
                    default: 
                        // All known tower types are handled above via UnitHandlerFactory
                        // This case should not be reached for known unit types
                        System.out.println("WARNING: Unhandled unit type: " + rc.getType());
                        break;
                    }
                //}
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

        // sense enemy robots and try to do a mop swing
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        for (RobotInfo enemyRobot: enemyRobots) {

            // get information about the enemy robot
            Team enemyBotTeam = rc.getTeam().opponent();
            UnitType enemyBotType = enemyRobot.getType();
            boolean isEnemyBotARobot = (enemyBotType == UnitType.MOPPER || enemyBotType == UnitType.SOLDIER || enemyBotType == UnitType.SPLASHER);
            MapLocation enemyBotLocation = enemyRobot.getLocation();
            // only mop swing at enemy robots
            if (isEnemyBotARobot && enemyBotTeam == enemyRobot.getTeam()) {
                if (enemyBotLocation.isAdjacentTo(rc.getLocation())) {
                    if (rc.canMopSwing(rc.getLocation().directionTo(enemyBotLocation))) {
                        System.out.println("Mop Swing! Booyah!");
                        rc.mopSwing(rc.getLocation().directionTo(enemyBotLocation));
                    }
                }
            }

        }

        // try to attack the current tile if possible
        PaintType paintOnCurrentTile = rc.senseMapInfo(rc.getLocation()).getPaint();
        if (paintOnCurrentTile.isEnemy()) {
            if (rc.canAttack(rc.getLocation())) {
                System.out.println("MOPPER: Attacking current tile");
                rc.attack(rc.getLocation());
            }
        }

        // try to attack adjacent tiles if possible
        MapInfo [] enemyTiles = rc.senseNearbyMapInfos(rc.getLocation());
        for (MapInfo enemyTile: enemyTiles) {
            PaintType enemyPaint = enemyTile.getPaint();
            if (enemyPaint.isEnemy()) {
                if (rc.canAttack(enemyTile.getMapLocation())) {
                    System.out.println("MOPPER: Attacking adjacent tiles");
                    rc.attack(enemyTile.getMapLocation());
                }
            }
        }

        // Attempt to find an enemy tile and move there.
        // Attack the enemy tile if it is in range
        // if no enemy tile exists, move randomly.
        MapLocation enemyLoc = MopperFunctions.findEnemyTile(rc);

        // check for a closest ruin
        MapLocation closestRuin = MopperFunctions.findClosestRuinWithEnemyTiles(rc);

        // rewritten movement logic
        if (enemyLoc == null && closestRuin == null) { // no enemy tile or ruin found
            MopperFunctions.attackNearestEnemy(rc, BaseUnitHandler.directions); // attack the nearest enemy
        } else if (enemyLoc != null && closestRuin == null) { // found enemy tile but no ruin
            MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions); // move toward the enemy
        } else if (enemyLoc == null && closestRuin != null) { // found ruin but no enemy tile
            MopperFunctions.moveToObjective(rc, closestRuin, BaseUnitHandler.directions); // move toward the closest ruin
        } else if (enemyLoc != null && closestRuin != null) { // found ruin and enemy tile.
            // pick the closer location
            int enemyDist = enemyLoc.distanceSquaredTo(rc.getLocation());
            int ruinDist = closestRuin.distanceSquaredTo(rc.getLocation());

            // choose the enemy tile if closer
            if (enemyDist < ruinDist) {
                MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions); // 
            } else if (ruinDist < enemyDist) { // choose the ruin if closer
                MopperFunctions.moveToObjective(rc, closestRuin, BaseUnitHandler.directions);
            } else { // both are at the same distance
                // always move toward the enemy
                MopperFunctions.moveToObjective(rc, enemyLoc, BaseUnitHandler.directions);
            }

            // move/attack randomly after doing the above
            MopperFunctions.attackNearestEnemy(rc, BaseUnitHandler.directions);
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
        
        // Find and attack the best target - only if it's actually worth it
	// i.e. it's not just painting our existing paint/territory
        MapLocation bestTarget = SplasherFunctions.findBestAttackTarget(rc);
        if (bestTarget != null 
	    && SplasherFunctions.shouldAttack(rc, bestTarget)
	    && SplasherFunctions.isWorthAttacking(rc, bestTarget)) {	//New check added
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

}