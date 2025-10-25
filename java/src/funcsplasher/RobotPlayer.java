package funcsplasher;

import battlecode.common.*;

import java.util.Random;

/**
 * RobotPlayer is the class that describes the Splasher robot strategy.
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
     */
    static int spawnIndex = 0;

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

        // You can also use indicators to save debug notes in replays.
        rc.setIndicatorString("Splasher ready for AoE attacks!");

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
        // Try multiple directions to find a valid build location
        boolean built = false;
        
        // Log tower status occasionally for debugging
        if (turnCount % 20 == 0) {
            System.out.println("Tower paint: " + rc.getPaint() + ", Action ready: " + rc.isActionReady());
        }
        
        // Try all 8 directions to find a valid build spot
        for (int i = 0; i < directions.length && !built; i++) {
            Direction dir = directions[(rng.nextInt(directions.length) + i) % directions.length];
            MapLocation nextLoc = rc.getLocation().add(dir);
            
            // Check if location is on the map and passable
            if (!rc.onTheMap(nextLoc)) {
                System.out.println("Location " + nextLoc + " is off map");
                continue;
            }
            
            // Round-robin spawning: try to build the robot type indicated by spawnIndex
            // 0 = SOLDIER, 1 = MOPPER, 2 = SPLASHER
            UnitType typeToBuild = null;
            String typeName = "";
            
            switch (spawnIndex) {
                case 0:
                    typeToBuild = UnitType.SOLDIER;
                    typeName = "SOLDIER";
                    break;
                case 1:
                    typeToBuild = UnitType.MOPPER;
                    typeName = "MOPPER";
                    break;
                case 2:
                    typeToBuild = UnitType.SPLASHER;
                    typeName = "SPLASHER";
                    break;
            }
            
            // Try to build the current robot type
            if (rc.canBuildRobot(typeToBuild, nextLoc)) {
                rc.buildRobot(typeToBuild, nextLoc);
                System.out.println("BUILT A " + typeName + " at " + nextLoc + " (round-robin index: " + spawnIndex + ")");
                built = true;
                
                // Move to next robot type in the round-robin sequence
                spawnIndex = (spawnIndex + 1) % 3;
                break; // Exit the direction loop since we successfully built
            } else {
                // Only log failures occasionally to avoid memory issues
                if (turnCount % 10 == 0) {
                    System.out.println(typeName + " build failed at " + nextLoc + 
                                     " - Paint: " + rc.getPaint() + 
                                     ", Action ready: " + rc.isActionReady());
                }
            }
        }
        
        if (!built && turnCount % 50 == 0) {
            System.out.println("Failed to build any robot this turn (next type: " + spawnIndex + ")");
        }

        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            System.out.println("Tower received message: '#" + m.getSenderID() + " " + m.getBytes());
        }
    }

    /**
     * Run a single turn for a Soldier.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runSoldier(RobotController rc) throws GameActionException{
        // Basic soldier behavior - move randomly and attack
        Direction dir = directions[rng.nextInt(directions.length)];
        if (rc.canMove(dir)){
            rc.move(dir);
        }
        // Try to attack nearby enemies
        RobotInfo[] nearbyEnemies = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (nearbyEnemies.length > 0 && rc.canAttack(nearbyEnemies[0].location)){
            rc.attack(nearbyEnemies[0].location);
        }
    }

    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException{
        // Basic mopper behavior - move randomly and mop swing
        Direction dir = directions[rng.nextInt(directions.length)];
        if (rc.canMove(dir)){
            rc.move(dir);
        }
        if (rc.canMopSwing(dir)){
            rc.mopSwing(dir);
        }
    }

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
}